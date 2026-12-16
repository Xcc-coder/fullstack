package com.minishop.controller;

import com.minishop.dto.CategoryCreateRequest;
import com.minishop.dto.CategoryUpdateRequest;
import com.minishop.entity.Category;
import com.minishop.service.CategoryService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类接口。
 * <p>
 * 当前提供五个接口：
 * <ul>
 *   <li>GET /api/categories：未删除分类列表</li>
 *   <li>GET /api/categories/{id}：按 id 查一条未删除分类</li>
 *   <li>POST /api/categories：新增一条分类</li>
 *   <li>PUT /api/categories/{id}：按 id 修改未删除分类的名称</li>
 *   <li>DELETE /api/categories/{id}：按 id 软删除未删除分类</li>
 * </ul>
 * GET 列表和 GET 详情路径不同：一个没有 {id}，一个有 {id}，Spring MVC 能区分开。
 * 不写商品接口，不接登录。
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
     * 按 id 查询一条分类。
     * <p>
     * 请求：GET http://localhost:8080/api/categories/3
     * 这个接口没有 JSON 请求体，id 只放在路径里。
     * <p>
     * 成功时返回完整分类 JSON，例如：
     * {"id":3,"name":"数码电器","createdAt":"...","updatedAt":"...","deleted":0}
     * <p>
     * 只返回 deleted = 0 的分类。id 不存在或已软删时，Service 抛出 CategoryNotFoundException，
     * 最终 HTTP 404，JSON 和修改、删除接口相同。
     *
     * @param id 要查询的分类 id
     * @return 未删除的完整分类
     */
    @GetMapping("/{id}")
    public Category getById(@PathVariable Long id) {
        // 是否存在、是否已软删，都由 Service 判断。Controller 只负责把 id 传进去、把结果返回。
        return categoryService.getActiveById(id);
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

    /**
     * 修改分类名称。
     * <p>
     * 请求：PUT http://localhost:8080/api/categories/3
     * Header：Content-Type: application/json
     * Body：{"name":"家居生活"}
     * <p>
     * @PathVariable 从路径里取出 {id}。
     * @Valid 校验 name：空值或超长会在进入本方法前返回 400。
     * id 不存在或已删除时，Service 抛出 CategoryNotFoundException，最终 HTTP 404。
     * <p>
     * 成功时返回更新后的完整分类 JSON。
     *
     * @param id      要修改的分类 id
     * @param request 请求体，至少包含 name
     * @return 更新后的分类
     */
    @PutMapping("/{id}")
    public Category update(@PathVariable Long id, @Valid @RequestBody CategoryUpdateRequest request) {
        // Controller 不判断分类是否存在，这个规则放在 Service，避免接口层和业务层各写一套。
        return categoryService.update(id, request);
    }

    /**
     * 软删除分类。
     * <p>
     * 请求：DELETE http://localhost:8080/api/categories/3
     * 这个接口没有 JSON 请求体，id 只放在路径里。
     * <p>
     * 成功时 HTTP 200，返回简单 JSON，例如：
     * {"id":3,"message":"分类已软删除"}
     * 这里不用 204，是为了自测时能直接看到被删的 id。
     * 真正的删除动作是把 deleted 改成 1，表里那一行还在。
     * <p>
     * id 不存在或已经删除时，返回 404，JSON 和修改接口相同。
     * 删完后再 GET 列表，这个 id 不应再出现；再 DELETE 同一 id 应 404。
     *
     * @param id 要删除的分类 id
     * @return 含被删 id 的简单结果
     */
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        // 业务规则在 Service：确认未删除、执行软删除、找不到就抛 404 异常。
        Long deletedId = categoryService.delete(id);

        // 组装简单成功结果。LinkedHashMap 保持字段顺序，方便对照。
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", deletedId);
        body.put("message", "分类已软删除");
        return body;
    }
}
