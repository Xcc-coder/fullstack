package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.dto.response.OrderItemView;
import com.minishop.dto.response.OrderView;
import com.minishop.entity.OrderItem;
import com.minishop.entity.Product;
import com.minishop.entity.ShopOrder;
import com.minishop.exception.BadRequestException;
import com.minishop.exception.OrderNotFoundException;
import com.minishop.exception.ProductNotFoundException;
import com.minishop.mapper.OrderItemMapper;
import com.minishop.mapper.ProductMapper;
import com.minishop.mapper.ShopOrderMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单写 MySQL 的那一段，包括下单和取消。
 * <p>
 * 为什么单独一个类：@Transactional 靠 Spring 代理生效。
 * 如果写在 OrderService 里，再由同一个类的另一个方法直接调用，代理不会介入，事务等于没开。
 * 拆到另一个 Bean 后，OrderService 注入本类再调用 create / cancel，事务才会包住下面这些写操作。
 * <p>
 * 下单必须一起成功，或一起失败：
 * <ol>
 *   <li>插入 shop_order</li>
 *   <li>插入 order_item</li>
 *   <li>扣减 product.stock</li>
 * </ol>
 * 取消也必须一起成功，或一起失败：先把待支付改成已取消，再按明细把库存加回去。
 * 任何一步抛出运行时异常，Spring 会回滚，数据库里不会留下「有订单没扣库存」或「订单已取消但库存没回来」。
 * Redis 购物车不在这个事务里。购物车等事务提交成功后再清，由 OrderService 负责。
 * <p>
 * 扣库存使用条件更新：{@code stock = stock - n WHERE stock >= n}。
 * 不能先 SELECT 库存，在 Java 里减完再 UPDATE。两个请求可能同时读到库存 1，然后都写成 0，最后一件被卖两次。
 * 把「够不够」放进 WHERE 后，数据库按行锁串行执行，不够的那次影响行数为 0，整单回滚。
 */
@Service
public class OrderWriteService {

    /**
     * 订单号时间部分。精确到毫秒，再拼用户 id 和随机数，降低撞号概率。
     */
    private static final DateTimeFormatter ORDER_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    /**
     * 订单主表。
     */
    @Resource
    private ShopOrderMapper shopOrderMapper;

    /**
     * 订单明细表。
     */
    @Resource
    private OrderItemMapper orderItemMapper;

    /**
     * 商品表。下单要核对上架和库存，并扣减库存。
     */
    @Resource
    private ProductMapper productMapper;

    /**
     * 在一个事务里完成下单写库。
     * <p>
     * rollbackFor 写成 Exception.class：默认只回滚运行时异常。
     * 本项目业务异常都是 RuntimeException，默认其实够用；显式写上，是为了读代码时能直接看到回滚范围。
     * 购物车内容由调用方传入，这里不再读 Redis。
     *
     * @param userId 当前登录用户 id
     * @param cart   下单当时的购物车：商品 id 到数量
     * @return 已写入的订单，含明细。cartCleared 此时还是 null，由外层补上
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderView create(Long userId, Map<Long, Integer> cart) {
        if (cart == null || cart.isEmpty()) {
            throw new BadRequestException("购物车是空的");
        }

        // 先全部校验，再开始写库。有一件不能买，整单失败，不会先插入半张订单。
        List<PreparedLine> lines = prepareLines(cart);

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalQuantity = 0;
        for (PreparedLine line : lines) {
            totalAmount = totalAmount.add(line.amount);
            totalQuantity += line.quantity;
        }

        ShopOrder order = new ShopOrder();
        order.setOrderNo(nextOrderNo(userId));
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setTotalQuantity(totalQuantity);
        order.setStatus(ShopOrder.STATUS_PENDING_PAY);
        order.setDeleted(0);
        shopOrderMapper.insert(order);

        List<OrderItem> savedItems = new ArrayList<>();
        for (PreparedLine line : lines) {
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setProductId(line.product.getId());
            // 快照：以后商品改名、改价，这张订单仍能对上成交时的信息。
            item.setProductName(line.product.getName());
            item.setProductPrice(line.product.getPrice());
            item.setQuantity(line.quantity);
            item.setAmount(line.amount);
            orderItemMapper.insert(item);
            savedItems.add(item);

            deductStock(line.product, line.quantity);
        }

        // 回查一次，把数据库生成的 createdAt 读回来。
        ShopOrder saved = shopOrderMapper.selectById(order.getId());
        return toView(saved == null ? order : saved, savedItems);
    }

    /**
     * 在一个事务里取消待支付订单，并回补库存。
     * <p>
     * 流程：
     * <ol>
     *   <li>确认订单存在且属于当前用户。</li>
     *   <li>条件更新：只有 status=10 才改成 40。影响行数为 0 说明已经取消过，或状态不允许取消。</li>
     *   <li>按明细把购买数量加回 product.stock。</li>
     * </ol>
     * 连点两次取消时，第二次条件更新失败，不会把库存加两次。
     *
     * @param userId  当前登录用户 id
     * @param orderId 订单 id
     * @return 取消后的订单详情
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderView cancel(Long userId, Long orderId) {
        ShopOrder order = requireOwnOrder(userId, orderId);
        if (order.getStatus() != null && order.getStatus() == ShopOrder.STATUS_CANCELLED) {
            throw new BadRequestException("订单已取消");
        }
        if (order.getStatus() == null || order.getStatus() != ShopOrder.STATUS_PENDING_PAY) {
            throw new BadRequestException("当前订单状态不能取消");
        }

        // 条件更新：并发两次取消时，只有一次能把 10 改成 40。
        int rows = shopOrderMapper.markCancelledIfPending(order.getId(), userId);
        if (rows == 0) {
            ShopOrder latest = shopOrderMapper.selectById(order.getId());
            if (latest == null || latest.getUserId() == null || !latest.getUserId().equals(userId)) {
                throw new OrderNotFoundException(orderId);
            }
            if (latest.getStatus() != null && latest.getStatus() == ShopOrder.STATUS_CANCELLED) {
                throw new BadRequestException("订单已取消");
            }
            throw new BadRequestException("当前订单状态不能取消");
        }

        List<OrderItem> items = listItems(order.getId());
        for (OrderItem item : items) {
            restoreStock(item);
        }

        ShopOrder saved = shopOrderMapper.selectById(order.getId());
        return toView(saved == null ? order : saved, items);
    }

    /**
     * 确认订单存在且属于当前用户。别人的订单按找不到处理。
     *
     * @param userId  当前用户 id
     * @param orderId 订单 id
     * @return 自己的订单
     */
    private ShopOrder requireOwnOrder(Long userId, Long orderId) {
        if (orderId == null) {
            throw new OrderNotFoundException(null);
        }
        ShopOrder order = shopOrderMapper.selectById(orderId);
        if (order == null || order.getUserId() == null || !order.getUserId().equals(userId)) {
            throw new OrderNotFoundException(orderId);
        }
        return order;
    }

    /**
     * 查出一笔订单的全部明细，按明细 id 排序。
     *
     * @param orderId 订单 id
     * @return 明细列表，没有时为空列表
     */
    private List<OrderItem> listItems(Long orderId) {
        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getOrderId, orderId);
        wrapper.orderByAsc(OrderItem::getId);
        List<OrderItem> items = orderItemMapper.selectList(wrapper);
        return items == null ? List.of() : items;
    }

    /**
     * 把一行明细的数量加回库存。
     *
     * @param item 订单明细
     */
    private void restoreStock(OrderItem item) {
        if (item.getProductId() == null || item.getQuantity() == null || item.getQuantity() < 1) {
            throw new BadRequestException("订单明细不完整，无法回补库存");
        }
        int rows = productMapper.restoreStock(item.getProductId(), item.getQuantity());
        if (rows == 0) {
            throw new ProductNotFoundException(item.getProductId());
        }
    }

    /**
     * 按下单当时的购物车，逐件确认商品还能买，并算好小计。
     *
     * @param cart 商品 id 到数量
     * @return 已校验的明细行，按商品 id 排序
     */
    private List<PreparedLine> prepareLines(Map<Long, Integer> cart) {
        List<Long> productIds = new ArrayList<>(cart.keySet());
        productIds.sort(Comparator.naturalOrder());

        List<PreparedLine> lines = new ArrayList<>();
        for (Long productId : productIds) {
            Integer quantity = cart.get(productId);
            if (quantity == null || quantity < 1) {
                throw new BadRequestException("购物车里有不合法的数量");
            }
            Product product = requireBuyableProduct(productId);
            requireStockEnough(product, quantity);
            if (product.getPrice() == null) {
                throw new BadRequestException("商品价格缺失，无法下单");
            }

            PreparedLine line = new PreparedLine();
            line.product = product;
            line.quantity = quantity;
            line.amount = product.getPrice().multiply(BigDecimal.valueOf(quantity));
            lines.add(line);
        }
        return lines;
    }

    /**
     * 扣减库存。
     * <p>
     * 前面 prepareLines 已经按当时读到的库存做过一次检查，那次检查只能挡住明显不够的请求。
     * 真正扣减必须再走条件更新：只有当前库存仍然足够、商品仍上架时，UPDATE 才会成功。
     * 影响行数为 0 时不能当成成功，否则可能出现订单写下了、库存却没扣，或库存被扣成负数。
     *
     * @param product  已经校验过的商品
     * @param quantity 本次购买数量
     */
    private void deductStock(Product product, int quantity) {
        int rows = productMapper.deductStockIfEnough(product.getId(), quantity);
        if (rows == 1) {
            return;
        }
        // 更新失败后再查一次，给页面更具体的原因。这时读到的是扣减失败后的当前状态。
        Product latest = productMapper.selectById(product.getId());
        if (latest == null) {
            throw new ProductNotFoundException(product.getId());
        }
        if (latest.getStatus() == null || latest.getStatus() != 1) {
            throw new BadRequestException("商品已下架，无法下单");
        }
        requireStockEnough(latest, quantity);
        // 商品还在、仍上架、库存看起来也够，但条件更新仍是 0 行。按库存不足处理，整单回滚。
        throw new BadRequestException("库存不足，无法下单。商品「" + latest.getName() + "」请刷新后重试");
    }

    /**
     * 确认商品存在、未删除、已上架。
     *
     * @param productId 商品 id
     * @return 可购买的商品
     */
    private Product requireBuyableProduct(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new ProductNotFoundException(productId);
        }
        if (product.getDeleted() != null && product.getDeleted() != 0) {
            throw new ProductNotFoundException(productId);
        }
        if (product.getStatus() == null || product.getStatus() != 1) {
            throw new BadRequestException("商品已下架，无法下单");
        }
        return product;
    }

    /**
     * 确认购买数量不超过当前库存。
     *
     * @param product  商品
     * @param quantity 准备购买的数量
     */
    private void requireStockEnough(Product product, int quantity) {
        int stock = product.getStock() == null ? 0 : product.getStock();
        if (quantity > stock) {
            throw new BadRequestException("库存不足，无法下单。商品「" + product.getName() + "」当前库存 " + stock);
        }
    }

    /**
     * 生成订单号。格式：MS + 时间 + 用户 id + 三位随机数。
     * 表上有唯一索引 uk_shop_order_no。万一撞号，插入失败，整个事务回滚，用户可以再提交一次。
     *
     * @param userId 当前用户 id
     * @return 订单号
     */
    private String nextOrderNo(Long userId) {
        int random = ThreadLocalRandom.current().nextInt(100, 1000);
        return "MS" + LocalDateTime.now().format(ORDER_NO_TIME) + userId + random;
    }

    /**
     * 把主表和明细收成接口返回对象。
     *
     * @param order 已保存的订单
     * @param items 已保存的明细
     * @return 订单详情
     */
    static OrderView toView(ShopOrder order, List<OrderItem> items) {
        OrderView view = new OrderView();
        view.setId(order.getId());
        view.setOrderNo(order.getOrderNo());
        view.setStatus(order.getStatus());
        view.setStatusText(statusText(order.getStatus()));
        view.setTotalAmount(order.getTotalAmount());
        view.setTotalQuantity(order.getTotalQuantity());
        view.setCreatedAt(order.getCreatedAt());

        List<OrderItemView> itemViews = new ArrayList<>();
        if (items != null) {
            for (OrderItem item : items) {
                OrderItemView itemView = new OrderItemView();
                itemView.setProductId(item.getProductId());
                itemView.setProductName(item.getProductName());
                itemView.setProductPrice(item.getProductPrice());
                itemView.setQuantity(item.getQuantity());
                itemView.setAmount(item.getAmount());
                itemViews.add(itemView);
            }
        }
        view.setItems(itemViews);
        return view;
    }

    /**
     * 把状态数字转成给人看的文字。
     *
     * @param status 订单状态
     * @return 状态文字
     */
    static String statusText(Integer status) {
        if (status != null && status == ShopOrder.STATUS_PENDING_PAY) {
            return "待支付";
        }
        if (status != null && status == ShopOrder.STATUS_CANCELLED) {
            return "已取消";
        }
        return "未知状态";
    }

    /**
     * 校验通过、准备写入的一行。只在本类内部使用。
     */
    private static class PreparedLine {
        private Product product;
        private int quantity;
        private BigDecimal amount;
    }
}
