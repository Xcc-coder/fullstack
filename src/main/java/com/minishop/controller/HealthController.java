package com.minishop.controller;

import com.minishop.dto.response.ApiResult;
import com.minishop.dto.response.HealthResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康检查接口。
 * <p>
 * 它不是商品/分类业务，只用来确认「进程起来了、HTTP 能通」。
 * 课程要求这一步就能访问 GET /health，并返回简单 JSON。
 * 成功响应和其他业务接口一样，包进 { code, message, data }。
 * data 里仍是原来的 HealthResult，页面或调用方继续读 status、app、message。
 * <p>
 * @Tag 把这个接口归到文档左侧的「健康检查」分组。
 */
@RestController
@Tag(name = "健康检查", description = "确认应用进程已经启动。成功响应为统一返回体。")
public class HealthController {

    /**
     * 健康检查。
     * <p>
     * 浏览器访问：http://localhost:8080/health
     * 成功时 HTTP 200，JSON 为：
     * {"code":200,"message":"成功","data":{"status":"UP","app":"mini-shop","message":"..."}}
     * <p>
     * @Operation 告诉文档：这个接口叫什么、做什么。
     *
     * @return 统一返回体，data 为健康检查对象
     */
    @SecurityRequirements
    @Operation(summary = "健康检查", description = "返回统一结构。成功 code=200，data 里是原来的 status / app / message。不探测 MySQL / Redis。不需要登录。")
    @ApiResponse(responseCode = "200", description = "统一成功返回体", content = @Content(schema = @Schema(implementation = ApiResult.class)))
    @GetMapping("/health")
    public ApiResult<HealthResult> health() {
        HealthResult body = new HealthResult();
        // 进程级存活标记。数据库是否查得到分类，请另外访问 GET /api/categories/list。
        body.setStatus("UP");
        // 应用标识，和 application.yml 里的 spring.application.name 对应。
        body.setApp("mini-shop");
        // 中文说明：应用已启动，分类列表走 /api/categories/list。
        body.setMessage("miniShop 已启动，分类列表见 GET /api/categories/list");
        // 原来的健康检查对象放进 data，外层用统一字段。
        return ApiResult.ok(body);
    }
}
