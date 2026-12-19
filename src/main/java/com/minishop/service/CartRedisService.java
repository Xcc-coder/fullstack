package com.minishop.service;

import com.minishop.exception.CartUnavailableException;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 购物车的 Redis Hash 读写。
 * <p>
 * 这一步只练 Redis 的 Hash，不新建购物车表。
 * Hash 可以理解成「一个 key 下面再挂一张小表」：
 * <ul>
 *   <li>key：{@code minishop:cart:{userId}}，一个登录用户一把购物车。</li>
 *   <li>field：商品 id，例如 {@code 1}。</li>
 *   <li>value：购买数量，例如 {@code 2}。</li>
 * </ul>
 * 下单成功后会 DEL 整把 key，购物车清空。
 * 清空必须发生在订单事务提交之后，不能和 MySQL 写操作绑在同一个数据库事务里。
 * 对应 redis-cli 命令大致是：
 * <pre>
 * HSET minishop:cart:1 1 2
 * HGETALL minishop:cart:1
 * HDEL minishop:cart:1 1
 * DEL minishop:cart:1
 * </pre>
 * 商品名称、价格不放进 Redis。那些字段会变，列表时再查 MySQL。
 * <p>
 * 和商品列表缓存不同：列表缓存失败可以退回数据库；购物车数据只在 Redis 里，
 * 读写失败必须抛出 CartUnavailableException，不能假装购物车是空的。
 */
@Service
public class CartRedisService {

    private static final Logger log = LoggerFactory.getLogger(CartRedisService.class);

    /**
     * 购物车 key 前缀。后面拼当前用户 id。
     * 和商品列表缓存 {@code minishop:product:list:} 分开，避免互相覆盖。
     */
    public static final String KEY_PREFIX = "minishop:cart:";

    /**
     * 字符串 Redis 客户端。Hash 的 field 和 value 都按字符串存，redis-cli 里能直接看懂。
     */
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 拼出某个用户的购物车 key。
     *
     * @param userId 当前登录用户 id
     * @return 例如 minishop:cart:1
     */
    public String buildKey(Long userId) {
        return KEY_PREFIX + userId;
    }

    /**
     * 读取某个用户购物车的全部 field / value。
     * Redis 返回的是 Map&lt;Object, Object&gt;，这里转成商品 id 到数量的映射。
     * 购物车为空时返回空 Map，不是 null。
     *
     * @param userId 当前登录用户 id
     * @return 商品 id 到数量
     */
    public Map<Long, Integer> getAll(Long userId) {
        String key = buildKey(userId);
        try {
            // HGETALL：一次取出这把 Hash 下的全部商品和数量。
            Map<Object, Object> raw = stringRedisTemplate.opsForHash().entries(key);
            if (raw == null || raw.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<Long, Integer> items = new LinkedHashMap<>();
            for (Map.Entry<Object, Object> entry : raw.entrySet()) {
                Long productId = parseLong(entry.getKey());
                Integer quantity = parseInteger(entry.getValue());
                // 脏数据直接跳过，避免一条坏 field 把整个列表接口打成 500。
                if (productId == null || quantity == null || quantity < 1) {
                    log.warn("购物车里有无法识别的数据，已跳过。key={} field={} value={}",
                            key, entry.getKey(), entry.getValue());
                    continue;
                }
                items.put(productId, quantity);
            }
            return items;
        } catch (CartUnavailableException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("读取购物车失败。key={}", key, ex);
            throw new CartUnavailableException("购物车暂时不可用，请确认 Redis 已启动", ex);
        }
    }

    /**
     * 读取购物车里某一件商品的数量。
     * 没有这件商品时返回 null。
     *
     * @param userId    当前登录用户 id
     * @param productId 商品 id
     * @return 数量；不存在时为 null
     */
    public Integer getQuantity(Long userId, Long productId) {
        String key = buildKey(userId);
        try {
            // HGET：只取一个 field。
            Object raw = stringRedisTemplate.opsForHash().get(key, String.valueOf(productId));
            return parseInteger(raw);
        } catch (Exception ex) {
            log.error("读取购物车商品数量失败。key={} productId={}", key, productId, ex);
            throw new CartUnavailableException("购物车暂时不可用，请确认 Redis 已启动", ex);
        }
    }

    /**
     * 写入或覆盖某一件商品的数量。
     * 对应 HSET。field 已存在就改数量，不存在就新增一行。
     *
     * @param userId    当前登录用户 id
     * @param productId 商品 id
     * @param quantity  写入后的数量
     */
    public void put(Long userId, Long productId, int quantity) {
        String key = buildKey(userId);
        try {
            stringRedisTemplate.opsForHash().put(key, String.valueOf(productId), String.valueOf(quantity));
        } catch (Exception ex) {
            log.error("写入购物车失败。key={} productId={} quantity={}", key, productId, quantity, ex);
            throw new CartUnavailableException("购物车暂时不可用，请确认 Redis 已启动", ex);
        }
    }

    /**
     * 清空某个用户的整份购物车。
     * 对应 DEL key。下单成功、MySQL 事务已经提交之后才调用。
     * key 本来就不存在时，Redis 也视为成功，不必先 HGETALL。
     *
     * @param userId 当前登录用户 id
     */
    public void clear(Long userId) {
        String key = buildKey(userId);
        try {
            stringRedisTemplate.delete(key);
        } catch (Exception ex) {
            log.error("清空购物车失败。key={}", key, ex);
            throw new CartUnavailableException("购物车暂时不可用，请确认 Redis 已启动", ex);
        }
    }

    /**
     * 从购物车删除一件商品。
     * 对应 HDEL。返回删掉的 field 个数，0 表示原来就没有。
     *
     * @param userId    当前登录用户 id
     * @param productId 商品 id
     * @return 实际删除的 field 个数
     */
    public long delete(Long userId, Long productId) {
        String key = buildKey(userId);
        try {
            Long removed = stringRedisTemplate.opsForHash().delete(key, String.valueOf(productId));
            return removed == null ? 0L : removed;
        } catch (Exception ex) {
            log.error("删除购物车商品失败。key={} productId={}", key, productId, ex);
            throw new CartUnavailableException("购物车暂时不可用，请确认 Redis 已启动", ex);
        }
    }

    /**
     * 把 Redis 里取出的值转成 Long。
     *
     * @param raw Hash field
     * @return 商品 id；转失败时为 null
     */
    private Long parseLong(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(raw));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 把 Redis 里取出的值转成 Integer。
     *
     * @param raw Hash value
     * @return 数量；转失败时为 null
     */
    private Integer parseInteger(Object raw) {
        if (raw == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(raw));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
