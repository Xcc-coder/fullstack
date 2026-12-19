package com.minishop.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 接口文档的基础信息配置。
 * <p>
 * Knife4j / springdoc 启动后会读取这个 OpenAPI Bean，
 * 把标题、版本、描述显示在文档页顶部。
 * 用户在 IDEA 启动应用后，打开 http://localhost:8080/doc.html 即可看到。
 */
@Configuration
public class OpenApiConfig {

    /**
     * 提供文档标题、版本和说明。
     * 这些文字只影响文档页展示，不改变任何接口路径或返回值。
     *
     * @return 给 springdoc 使用的 OpenAPI 描述对象
     */
    @Bean
    public OpenAPI miniShopOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        // 文档页顶部的标题。
                        .title("miniShop 接口文档")
                        // 文档版本，方便对照当前后端做到哪一步。
                        .version("0.0.1")
                        // 说明当前约定：查询 GET，提交 POST，不用 PUT / DELETE。
                        .description("简易商城后端。查询用 GET，提交用 POST，不用 PUT / DELETE。"
                                + "业务接口统一返回 { code, message, data }：成功 code=200，失败用 400 / 401 / 404 等，data 放原来的业务对象，没有数据时为 null。"
                                + "当前包含健康检查、登录 / 退出、分类 list / get / create / update / delete，商品 list / get / create / update / delete，购物车 list / add / update / delete，订单 create / get / list / cancel，以及用户、角色、权限点管理。"
                                + "商品列表分页：page 从 1 开始，size 默认 10，最大 50；data 为 records / total / page / size / fromCache。列表可传 keyword 按商品名模糊搜索。records 和详情都带 categoryName。分类列表仍返回全量。"
                                + "商品列表先读 Redis：同一组 page、size、categoryId、status、keyword 命中时 fromCache=true；未命中查库并写入缓存，TTL 5 分钟，fromCache=false。商品新增、修改、删除成功后清理商品列表缓存。"
                                + "删除分类前会检查该分类下还有没有未删除商品。还有商品时返回 400，message 为「该分类下还有商品，不能删除」。"
                                + "购物车按登录用户存在 Redis Hash：key 为 minishop:cart:{userId}，field 为商品 id，value 为数量。购物车和订单接口只要求登录，不另挂商品管理权限。"
                                + "提交订单：POST /api/orders/create，按当前用户购物车下单。写 shop_order、order_item 并扣库存放在同一个 @Transactional 里。扣库存使用条件更新 stock = stock - n WHERE stock >= n，避免并发超卖。成功后状态为 10 待支付，并尽量清空购物车。查看自己的订单：GET /api/orders/get?id=。我的订单列表：GET /api/orders/list。取消待支付订单：POST /api/orders/cancel，成功后状态变为 40，并回补库存。"
                                + "分类、商品、购物车和订单接口，包括列表，都需要登录。请求头带 Authorization: Bearer token。"
                                + "登录后 GET /api/auth/me 会返回 roles 和 permissions。POST /api/auth/logout 会把当前 token 的 jti 写入 Redis 黑名单，再用这张 token 会 401。"
                                + "用户管理：GET /api/users/list、GET /api/users/get、POST /api/users/create、POST /api/users/update、POST /api/users/delete。返回结果不含密码。分配角色时提交完整 roleIds。"
                                + "角色管理：GET /api/roles/list、GET /api/roles/get、POST /api/roles/create、POST /api/roles/update、POST /api/roles/delete。修改角色时提交完整 permissionIds。权限点只读：GET /api/permissions/list。"
                                + "分类、商品、用户、角色接口按权限拦截：没有对应权限时 HTTP 和业务码都是 403，message 为「没有权限执行此操作」。"
                                + "读接口也挂了权限：category:list / category:get / product:list / product:get / user:list / role:list / permission:list。"
                                + "写接口分别是 create / update / delete。viewer 没有用户和角色管理权限。"
                                + "文档页 /doc.html 和 /v3/api-docs 不走这套包装，也不要求登录。"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("登录成功后把 data.token 填到这里。")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
