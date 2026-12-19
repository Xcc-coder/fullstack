package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minishop.dto.response.OrderPageResult;
import com.minishop.dto.response.OrderSummaryView;
import com.minishop.dto.response.OrderView;
import com.minishop.entity.OrderItem;
import com.minishop.entity.ShopOrder;
import com.minishop.exception.BadRequestException;
import com.minishop.exception.OrderNotFoundException;
import com.minishop.exception.UnauthorizedException;
import com.minishop.mapper.OrderItemMapper;
import com.minishop.mapper.ShopOrderMapper;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 订单业务层。
 * <p>
 * 这一步做四件事：提交订单、查看自己的订单、分页列出自己的订单、取消待支付订单。
 * 下单会写 MySQL 的 shop_order、order_item，并扣减 product.stock。
 * 取消会把订单改成已取消，并按明细把库存加回去。
 * 这些写操作放在 OrderWriteService 的事务里。
 * <p>
 * 购物车在 Redis，进不了 MySQL 事务。所以必须等订单事务提交成功后，再清空购物车。
 * 如果先清空购物车、后写订单失败，用户会既没有订单，购物车也空了。
 * <p>
 * 订单只要求登录。每个用户只能给自己下单，也只能看自己的订单。请求体里不要传 userId。
 * 这一步不做支付。超时未支付自动关单放到后面的定时任务。
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    /**
     * 购物车 Redis。下单前读出当前用户买了什么。
     */
    @Resource
    private CartRedisService cartRedisService;

    /**
     * 真正写订单、扣库存的事务方法。
     */
    @Resource
    private OrderWriteService orderWriteService;

    /**
     * 订单主表。查详情用。
     */
    @Resource
    private ShopOrderMapper shopOrderMapper;

    /**
     * 订单明细表。查详情用。
     */
    @Resource
    private OrderItemMapper orderItemMapper;

    /**
     * 商品列表缓存。扣库存后列表里的库存会变，要清掉旧缓存。
     */
    @Resource
    private ProductListCacheService productListCacheService;

    /**
     * 用当前用户的购物车提交订单。
     * <p>
     * 流程：
     * <ol>
     *   <li>从 Redis 读出购物车。空车直接失败。</li>
     *   <li>调用事务方法写订单、写明细、扣库存。失败则整单回滚，购物车保持原样。</li>
     *   <li>事务成功后清空 Redis 购物车，并清理商品列表缓存。</li>
     * </ol>
     *
     * @param userId 当前登录用户 id
     * @return 新订单详情
     */
    public OrderView create(Long userId) {
        requireUserId(userId);

        Map<Long, Integer> cart = cartRedisService.getAll(userId);
        // create 返回时，OrderWriteService 上的事务已经提交。这时再动 Redis 才安全。
        OrderView view = orderWriteService.create(userId, cart);

        boolean cartCleared = clearCartQuietly(userId);
        view.setCartCleared(cartCleared);
        // 库存变了。商品列表缓存最多还能留 5 分钟，所以成功后立刻清掉。
        productListCacheService.evictAll();
        return view;
    }

    /**
     * 查看当前用户自己的一笔订单。
     * 订单不存在、已删除、或属于别人，都按找不到处理。
     *
     * @param userId  当前登录用户 id
     * @param orderId 订单 id
     * @return 订单详情
     */
    public OrderView getOwn(Long userId, Long orderId) {
        requireUserId(userId);
        if (orderId == null) {
            throw new OrderNotFoundException(null);
        }

        ShopOrder order = shopOrderMapper.selectById(orderId);
        if (order == null || order.getUserId() == null || !order.getUserId().equals(userId)) {
            throw new OrderNotFoundException(orderId);
        }

        LambdaQueryWrapper<OrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderItem::getOrderId, order.getId());
        wrapper.orderByAsc(OrderItem::getId);
        List<OrderItem> items = orderItemMapper.selectList(wrapper);
        return OrderWriteService.toView(order, items);
    }

    /**
     * 分页查询当前用户自己的订单。
     * <p>
     * 只返回当前 userId 的未删除订单。status 可选：10 待支付，40 已取消。
     * 不传 status 时两种都返回。按 id 从新到旧排列。
     * 列表 records 是摘要，不含明细。
     *
     * @param userId 当前登录用户 id
     * @param status 可选状态筛选
     * @param page   页码，从 1 开始
     * @param size   每页条数
     * @return 分页结果
     */
    public OrderPageResult listOwn(Long userId, Integer status, long page, long size) {
        requireUserId(userId);
        requireKnownStatus(status);

        LambdaQueryWrapper<ShopOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShopOrder::getUserId, userId);
        wrapper.eq(status != null, ShopOrder::getStatus, status);
        wrapper.orderByDesc(ShopOrder::getId);

        Page<ShopOrder> mpPage = new Page<>(page, size);
        shopOrderMapper.selectPage(mpPage, wrapper);

        List<OrderSummaryView> records = new ArrayList<>();
        if (mpPage.getRecords() != null) {
            for (ShopOrder order : mpPage.getRecords()) {
                records.add(toSummary(order));
            }
        }

        OrderPageResult result = new OrderPageResult();
        result.setRecords(records);
        result.setTotal(mpPage.getTotal());
        result.setPage(mpPage.getCurrent());
        result.setSize(mpPage.getSize());
        return result;
    }

    /**
     * 取消当前用户自己的待支付订单，并回补库存。
     *
     * @param userId  当前登录用户 id
     * @param orderId 订单 id
     * @return 取消后的订单详情
     */
    public OrderView cancel(Long userId, Long orderId) {
        requireUserId(userId);
        OrderView view = orderWriteService.cancel(userId, orderId);
        // 库存加回去了。商品列表缓存要清掉，避免页面还显示旧库存。
        productListCacheService.evictAll();
        return view;
    }

    /**
     * 订单事务已经成功后再清购物车。
     * 清失败不能把已经提交的订单假装成没下成，所以这里只记日志，把 cartCleared=false 交给调用方。
     *
     * @param userId 当前用户 id
     * @return 购物车是否已经清空
     */
    private boolean clearCartQuietly(Long userId) {
        try {
            cartRedisService.clear(userId);
            return true;
        } catch (Exception ex) {
            log.warn("订单已生成，但清空购物车失败。userId={}", userId, ex);
            return false;
        }
    }

    /**
     * 订单必须能确定当前用户。
     *
     * @param userId 请求属性里的登录用户 id
     */
    private void requireUserId(Long userId) {
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
    }

    /**
     * 列表筛选只接受已经存在的状态。不传表示不筛选。
     *
     * @param status 查询参数里的状态
     */
    private void requireKnownStatus(Integer status) {
        if (status == null) {
            return;
        }
        if (status != ShopOrder.STATUS_PENDING_PAY && status != ShopOrder.STATUS_CANCELLED) {
            throw new BadRequestException("订单状态只能是 10 或 40");
        }
    }

    /**
     * 把订单主表收成列表行。
     *
     * @param order 订单
     * @return 列表摘要
     */
    private OrderSummaryView toSummary(ShopOrder order) {
        OrderSummaryView view = new OrderSummaryView();
        view.setId(order.getId());
        view.setOrderNo(order.getOrderNo());
        view.setStatus(order.getStatus());
        view.setStatusText(OrderWriteService.statusText(order.getStatus()));
        view.setTotalAmount(order.getTotalAmount());
        view.setTotalQuantity(order.getTotalQuantity());
        view.setCreatedAt(order.getCreatedAt());
        return view;
    }
}
