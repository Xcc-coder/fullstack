package com.minishop.controller;

import com.minishop.entity.Category;
import com.minishop.service.CategoryService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类接口。
 * <p>
 * 这一步只提供一个只读接口：GET /api/categories。
 * 不写新增、修改、删除，也不写商品接口，不接登录。
 * <p>
 * @RestController = @Controller + 返回值直接写成 HTTP 响应体。
 * 返回 List&lt;Category&gt; 时，Spring MVC 会用 Jackson 转成 JSON 数组。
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
}
