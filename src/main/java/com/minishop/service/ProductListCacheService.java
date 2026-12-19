package com.minishop.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minishop.dto.response.ProductPageResult;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 商品列表的 Redis 缓存。
 * <p>
 * 只缓存 GET /api/products/list 的分页结果，不缓存详情。
 * JWT 原文不放进这份缓存。退出后的作废名单由 JwtDenyRedisService 单独保存。
 * 读写流程：
 * <ol>
 *   <li>按 page、size、categoryId、status、keyword 拼出缓存 key。</li>
 *   <li>命中：把 JSON 反序列化成 ProductPageResult，fromCache 设为 true，直接返回。</li>
 *   <li>未命中：调用方去查库，再把结果写入 Redis，TTL 5 分钟。</li>
 * </ol>
 * 写入 Redis 时 fromCache 固定为 false，避免下次命中时还带着「数据库」标记。
 * 商品 create / update / delete 成功后，以及下单扣库存、取消订单回补库存成功后，按前缀扫掉全部商品列表 key。
 * 不同筛选、不同页码各自一份 key，改一条商品后都可能过期，所以要整组清掉。
 * <p>
 * Redis 连不上、JSON 坏了、删除失败时，只打日志，不抛给接口。
 * 列表查询退回数据库；写操作已经成功，缓存稍后靠 TTL 过期。
 */
@Service
public class ProductListCacheService {

    private static final Logger log = LoggerFactory.getLogger(ProductListCacheService.class);

    /**
     * 商品列表缓存的 key 前缀。
     * 清理时按这个前缀 SCAN，只删商品列表，不动其他以后可能出现的 Redis key。
     */
    public static final String KEY_PREFIX = "minishop:product:list:";

    /**
     * 列表缓存存活时间。5 分钟后 Redis 自动删掉，下次请求会重新查库。
     * 商品被修改后不等这 5 分钟，会立刻按前缀清理。
     */
    public static final Duration TTL = Duration.ofMinutes(5);

    /**
     * 字符串 Redis 客户端。key 和 value 都是字符串，value 存分页结果的 JSON。
     */
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * Spring Boot 自带的 Jackson。把 ProductPageResult 和 JSON 互转。
     * ProductView 上的 LocalDateTime 也会按项目已有的日期序列化方式写出。
     */
    @Resource
    private ObjectMapper objectMapper;

    /**
     * 按本次查询条件拼缓存 key。
     * <p>
     * 规则：{@code minishop:product:list:page:{page}:size:{size}:categoryId:{id或all}:status:{status或all}:keyword:{关键字或all}}
     * <ul>
     *   <li>没传 categoryId 写成 all，表示不按分类筛选。不要省略这一段，否则「全部」和某个分类会撞 key。</li>
     *   <li>没传 status 同样写成 all。</li>
     *   <li>没传 keyword 或关键字是空白，也写成 all。不同关键字必须是不同 key，否则搜「鼠标」可能命中「键盘」的缓存。</li>
     *   <li>关键字会做 URL 编码。中文、空格、冒号进 key 后仍能区分，redis-cli 里也能对上。</li>
     *   <li>page、size 用 Controller 已经补过默认值后的实际数字。</li>
     * </ul>
     * 例子：page=1、size=10、不筛选 →
     * {@code minishop:product:list:page:1:size:10:categoryId:all:status:all:keyword:all}
     *
     * @param categoryId 可选分类筛选
     * @param status     可选上下架筛选
     * @param keyword    可选商品名关键字
     * @param page       页码，从 1 开始
     * @param size       每页条数
     * @return 完整 Redis key
     */
    public String buildKey(Long categoryId, Integer status, String keyword, long page, long size) {
        String categoryPart = categoryId == null ? "all" : String.valueOf(categoryId);
        String statusPart = status == null ? "all" : String.valueOf(status);
        String keywordPart = encodeKeyword(keyword);
        return KEY_PREFIX
                + "page:" + page
                + ":size:" + size
                + ":categoryId:" + categoryPart
                + ":status:" + statusPart
                + ":keyword:" + keywordPart;
    }

    /**
     * 把搜索关键字变成可以放进 Redis key 的一段。
     * 空白当成没搜索。非空时做 UTF-8 URL 编码，避免关键字里的冒号把 key 分段弄乱。
     *
     * @param keyword 原始关键字，允许为 null
     * @return all，或编码后的关键字
     */
    private String encodeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return "all";
        }
        return URLEncoder.encode(keyword.trim(), StandardCharsets.UTF_8);
    }

    /**
     * 读缓存。命中则返回分页结果，并把 fromCache 设为 true。
     * 未命中、Redis 异常或 JSON 无法解析时返回 null，调用方再去查库。
     *
     * @param key buildKey 得到的完整 key
     * @return 缓存中的分页结果；没有可用缓存时为 null
     */
    public ProductPageResult get(String key) {
        try {
            String json = stringRedisTemplate.opsForValue().get(key);
            if (json == null || json.isBlank()) {
                return null;
            }
            ProductPageResult cached = objectMapper.readValue(json, ProductPageResult.class);
            // 这次响应来自 Redis。页面用这个字段显示「缓存」。
            cached.setFromCache(true);
            return cached;
        } catch (Exception ex) {
            // Redis 没开、密码不对、JSON 损坏，都当未命中，避免列表接口直接 500。
            log.warn("读取商品列表缓存失败，将查询数据库。key={}", key, ex);
            return null;
        }
    }

    /**
     * 把刚查到的分页结果写入 Redis，并设置 5 分钟 TTL。
     * 写入前把 fromCache 设为 false，缓存里存的是「当时查库得到的结果」。
     * 写失败只打日志，本次响应仍然把数据库结果交给调用方。
     *
     * @param key    与查询条件对应的 key
     * @param result 数据库查出的分页结果，records 不要为 null
     */
    public void put(String key, ProductPageResult result) {
        if (result == null) {
            return;
        }
        try {
            // 缓存内容本身来自数据库。下次命中时再改成 true。
            result.setFromCache(false);
            String json = objectMapper.writeValueAsString(result);
            stringRedisTemplate.opsForValue().set(key, json, TTL);
        } catch (JsonProcessingException ex) {
            log.warn("商品列表结果无法序列化，本次不写入 Redis。key={}", key, ex);
        } catch (Exception ex) {
            log.warn("写入商品列表缓存失败，本次仍返回数据库结果。key={}", key, ex);
        }
    }

    /**
     * 商品新增、修改、删除成功后，以及下单扣库存、取消订单回补库存成功后，清掉所有商品列表缓存。
     * <p>
     * 为什么整组清：同一条商品可能出现在「全部分类」「某个分类」「上架」「某页」多把 key 里。
     * 学习阶段用前缀 SCAN 最直观：匹配 {@code minishop:product:list:*}，找到就删。
     * 用 SCAN 而不是 KEYS，是为了不在 Redis 上一次性堵住。本机商品列表 key 很少，效果一样。
     * 删除失败时靠 5 分钟 TTL 兜底，不会把已经成功的写操作回滚。
     */
    public void evictAll() {
        try {
            ScanOptions options = ScanOptions.scanOptions()
                    .match(KEY_PREFIX + "*")
                    .count(100)
                    .build();
            List<String> keys = new ArrayList<>();
            // try-with-resources 会关掉 SCAN 游标，避免连接占着不放。
            try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {
                while (cursor.hasNext()) {
                    keys.add(cursor.next());
                }
            }
            if (!keys.isEmpty()) {
                stringRedisTemplate.delete(keys);
            }
        } catch (Exception ex) {
            log.warn("清理商品列表缓存失败。旧数据最多再保留 {} 分钟。", TTL.toMinutes(), ex);
        }
    }
}
