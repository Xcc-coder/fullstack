package com.minishop.controller;

import com.minishop.dto.CategoryCreateRequest;
import com.minishop.entity.Category;
import com.minishop.service.CategoryService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类接口。
 * <p>
 * 当前提供两个接口：
 * <ul>
 *   <li>GET /api/categories：未删除分类列表</li>
 *   <li>POST /api/categories：新增一条分类</li>
 * </ul>
 * 不写修改、删除，也不写商品接口，不接登录。
 * <p>
 * @RestController = @Controller + 返回值直接写成 HTTP 响应体。
 * 返回 Category 或 List&lt;Category&gt; 时，Spring MVC 会用 Jackson 转成 JSON。
 */
@RestController
// 这个类下面的接口路径都以 /api/categories 开头，避免每个方法重复写完整前缀。
@RequestMapping("/api/categories")
public class CategoryController {

    /**
     * 分类业务。Controller 只负责接请求、调 Service、把结果返回。
     */
    @Resource
    private CategoryService categoryService;

    /**
     * 查询未删除分类列表。
     * <p>
     * 浏览器或 Postman 访问：GET http://localhost:8080/api/categories
     * <p>
     * 没有分类时返回 []，HTTP 状态码仍是 200。空列表表示「查成功了，只是没有数据」。
     *
     * @return 未删除分类的 JSON 数组
     */
    @GetMapping
    public List<Category> list() {
        // 把查询交给 Service。Controller 里不写 SQL，也不直接注入 Mapper。
        return categoryService.listActive();
    }

    /**
     * 新增分类。
     * <p>
     * 请求：POST http://localhost:8080/api/categories
     * Header：Content-Type: application/json
     * Body：{"name":"家居日用"}
     * <p>
     * @RequestBody 表示从 JSON 请求体读取数据，并转成 CategoryCreateRequest。
     * @Valid 打开校验：name 为空或超过 50 字时，请求进不了这个方法，框架直接返回 400。
     * <p>
     * 成功时返回新建后的分类 JSON，里面带数据库生成的 id。
     *
     * @param request 请求体，至少包含 name
     * @return 新建后的分类
     */
    @PostMapping
    public Category create(@Valid @RequestBody CategoryCreateRequest request) {
        // 校验和 JSON 解析已经由 Spring MVC 做完。这里只把业务交给 Service。
        return categoryService.create(request);
    }
}
