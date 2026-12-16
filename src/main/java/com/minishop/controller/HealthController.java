package com.minishop.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查接口。
 * <p>
 * 它不是商品/分类业务，只用来确认「进程起来了、HTTP 能通」。
 * 课程要求这一步就能访问 GET /health，并返回简单 JSON。
 * <p>
 * 为什么单独放一个 Controller：
 * <ul>
 *   <li>@RestController 表示这个类的返回值直接写成 HTTP 响应体，这里是 JSON。</li>
 *   <li>不写商品列表、不写下单，避免把业务代码混进骨架。</li>
 *   <li>本机 MySQL、Redis 都没开时，这个接口仍然应该能通，用来验收架子是否搭好。</li>
 * </ul>
 */
@RestController
public class HealthController {

    /**
     * 健康检查。
     * <p>
     * 浏览器访问：http://localhost:8080/health
     * <p>
     * 返回的 JSON 字段含义：
     * <ul>
     *   <li>status：固定 UP，表示当前进程认为自己活着。这里不探测 MySQL / Redis，
     *       因为这一步故意没连它们。</li>
     *   <li>app：应用名，方便确认打到的是 miniShop，而不是本机其它 8080 服务。</li>
     *   <li>message：给人看的一句说明。</li>
     * </ul>
     *
     * @return 一个 Map。Spring MVC 会用 Jackson 把它序列化成 JSON 字符串。
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        // LinkedHashMap 保持插入顺序，返回的 JSON 字段顺序稳定，方便对照。
        Map<String, Object> body = new LinkedHashMap<>();
        // 进程级存活标记。真正的数据库探活留给下一步打开数据源之后再做。
        body.put("status", "UP");
        // 应用标识，和 application.yml 里的 spring.application.name 对应。
        body.put("app", "mini-shop");
        // 中文说明：骨架已启动，业务接口还没写。
        body.put("message", "miniShop 骨架已启动，商品和分类接口下一步再写");
        return body;
    }
}
