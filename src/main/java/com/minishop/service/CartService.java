package com.minishop.service;

import com.minishop.dto.request.CartAddRequest;
import com.minishop.dto.response.CartItemView;
import com.minishop.dto.response.CartListResult;
import com.minishop.dto.request.CartUpdateRequest;
import com.minishop.entity.Product;
import com.minishop.exception.BadRequestException;
import com.minishop.exception.CartItemNotFoundException;
import com.minishop.exception.ProductNotFoundException;
import com.minishop.exception.UnauthorizedException;
import com.minishop.mapper.ProductMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 购物车业务层。
 * <p>
 * 这一步做四件事：查看当前用户购物车、加入商品、改数量、删除一件商品。
 * 数据存在 Redis Hash，商品是否可买仍以 MySQL 的 product 表为准。
 * <p>
 * 购物车属于「当前登录用户自己的数据」，所以接口只要求登录，不另挂商品管理权限。
 * viewer 账号也可以把自己能看到的上架商品加入购物车。
 * 下单、扣库存、事务在 OrderService / OrderWriteService。购物车这一层仍然只改 Redis Hash。
 */
@Service
public class CartService {

    /**
     * 商品 Mapper。加入、改数量、列表都要核对商品是否还在、是否上架、库存够不够。
     */
    @Resource
    private ProductMapper productMapper;

    /**
     * 购物车 Redis Hash。
     */
    @Resource
    private CartRedisService cartRedisService;

    /**
     * 查询当前用户的购物车。
     * <p>
     * 先从 Redis 取出商品 id 和数量，再逐个查商品表补上名称、价格、库存。
     * 商品后来被删或下架时，这一行仍返回，但 available=false，方便用户自己删掉。
     *
     * @param userId 当前登录用户 id
     * @return 购物车列表；没有商品时 items 为空数组
     */
    public CartListResult list(Long userId) {
        requireUserId(userId);

        Map<Long, Integer> stored = cartRedisService.getAll(userId);
        List<CartItemView> items = new ArrayList<>();
        int totalQuantity = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;

        // Hash 本身不保证顺序。这里按商品 id 排序，页面每次看到的顺序才稳定。
        List<Long> productIds = new ArrayList<>(stored.keySet());
        productIds.sort(Comparator.naturalOrder());

        for (Long productId : productIds) {
            Integer quantity = stored.get(productId);
            CartItemView item = buildItem(productId, quantity);
            items.add(item);
            totalQuantity += quantity;
            // 只有当前还能买、并且有价格的行，才计入合计。
            if (Boolean.TRUE.equals(item.getAvailable()) && item.getAmount() != null) {
                totalAmount = totalAmount.add(item.getAmount());
            }
        }

        CartListResult result = new CartListResult();
        result.setItems(items);
        result.setTotalQuantity(totalQuantity);
        result.setTotalAmount(totalAmount);
        return result;
    }

    /**
     * 把商品加入当前用户的购物车。
     * 如果购物车里已经有这件商品，就把数量累加。
     *
     * @param userId  当前登录用户 id
     * @param request 商品 id 和本次增加的数量
     * @return 加入后的购物车列表
     */
    public CartListResult add(Long userId, CartAddRequest request) {
        requireUserId(userId);

        Product product = requireBuyableProduct(request.getProductId());
        int addQuantity = request.getQuantity();

        Integer current = cartRedisService.getQuantity(userId, product.getId());
        int nextQuantity = (current == null ? 0 : current) + addQuantity;
        requireStockEnough(product, nextQuantity);

        cartRedisService.put(userId, product.getId(), nextQuantity);
        return list(userId);
    }

    /**
     * 把购物车里某件商品改成指定数量。
     * 购物车里没有这件商品时失败，不会悄悄新增。新增请走 add。
     *
     * @param userId  当前登录用户 id
     * @param request 商品 id 和修改后的数量
     * @return 修改后的购物车列表
     */
    public CartListResult update(Long userId, CartUpdateRequest request) {
        requireUserId(userId);

        Integer current = cartRedisService.getQuantity(userId, request.getProductId());
        if (current == null) {
            throw new CartItemNotFoundException(request.getProductId());
        }

        Product product = requireBuyableProduct(request.getProductId());
        requireStockEnough(product, request.getQuantity());

        cartRedisService.put(userId, product.getId(), request.getQuantity());
        return list(userId);
    }

    /**
     * 从当前用户购物车里拿掉一件商品。
     * 只删 Redis Hash 的 field，不改 product 表。
     *
     * @param userId    当前登录用户 id
     * @param productId 商品 id
     * @return 被拿掉的商品 id
     */
    public Long delete(Long userId, Long productId) {
        requireUserId(userId);

        long removed = cartRedisService.delete(userId, productId);
        if (removed == 0L) {
            throw new CartItemNotFoundException(productId);
        }
        return productId;
    }

    /**
     * 组装购物车的一行。
     * 商品已删除时仍返回这一行，避免 Redis 里有数据、页面却完全看不见。
     *
     * @param productId 商品 id
     * @param quantity  购买数量
     * @return 列表行
     */
    private CartItemView buildItem(Long productId, Integer quantity) {
        CartItemView item = new CartItemView();
        item.setProductId(productId);
        item.setQuantity(quantity);

        // @TableLogic 会让 selectById 自动过滤 deleted = 1。已删商品这里是 null。
        Product product = productMapper.selectById(productId);
        if (product == null) {
            item.setName("商品已下架或已删除");
            item.setAvailable(false);
            return item;
        }

        item.setName(product.getName());
        item.setPrice(product.getPrice());
        item.setStock(product.getStock());
        item.setStatus(product.getStatus());

        boolean onSale = product.getStatus() != null && product.getStatus() == 1;
        boolean stockEnough = product.getStock() != null && product.getStock() >= quantity;
        item.setAvailable(onSale && stockEnough);

        if (product.getPrice() != null) {
            item.setAmount(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }
        return item;
    }

    /**
     * 确认商品存在、未删除、已上架。加入和改数量都走这一段。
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
        // status=1 才是上架。下架商品不允许再加入或改数量。
        if (product.getStatus() == null || product.getStatus() != 1) {
            throw new BadRequestException("商品已下架");
        }
        return product;
    }

    /**
     * 确认购买数量不超过当前库存。这一步只校验，不扣库存。
     *
     * @param product  已确认可购买的商品
     * @param quantity 准备写入购物车的数量
     */
    private void requireStockEnough(Product product, int quantity) {
        int stock = product.getStock() == null ? 0 : product.getStock();
        if (quantity > stock) {
            throw new BadRequestException("库存不足，当前库存 " + stock);
        }
    }

    /**
     * 购物车必须能确定当前用户。拦截器正常工作时 userId 不会为空；这里再挡一层。
     *
     * @param userId 请求属性里的登录用户 id
     */
    private void requireUserId(Long userId) {
        if (userId == null) {
            throw new UnauthorizedException("请先登录");
        }
    }
}
