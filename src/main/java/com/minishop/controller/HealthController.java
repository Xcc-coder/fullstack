package com.minishop.controller;

import com.minishop.dto.HealthResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康检查接口。
 * <p>
 * 它不是商品/分类业务，只用来确认「进程起来了、HTTP 能通」。
 * 课程要求这一步就能访问 GET /health，并返回简单 JSON。
 * <p>
 * @Tag 把这个接口归到文档左侧的「健康检查」分组。
 */
@RestController
@Tag(name = "健康检查", description = "确认应用进程已经启动")
public class HealthController {

    /**
     * 健康检查。
     * <p>
     * 浏览器访问：http://localhost:8080/health
     * <p>
     * @Operation 告诉文档：这个接口叫什么、做什么。不改变路径和返回字段。
     *
     * @return 健康检查 JSON，字段为 status、app、message
     */
    @Operation(summary = "健康检查", description = "返回进程是否存活。不探测 MySQL / Redis。分类数据请看 GET /api/categories/list。")
    @GetMapping("/health")
    public HealthResult health() {
        HealthResult body = new HealthResult();
        // 进程级存活标记。数据库是否查得到分类，请另外访问 GET /api/categories/list。
        body.setStatus("UP");
        // 应用标识，和 application.yml 里的 spring.application.name 对应。
        body.setApp("mini-shop");
        // 中文说明：应用已启动，分类列表走 /api/categories/list。
        body.setMessage("miniShop 已启动，分类列表见 GET /api/categories/list");
        return body;
    }
}
