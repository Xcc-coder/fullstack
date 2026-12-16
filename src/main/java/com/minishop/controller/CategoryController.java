package com.minishop.controller;

import com.minishop.dto.CategoryCreateRequest;
import com.minishop.dto.CategoryDeleteRequest;
import com.minishop.dto.CategoryUpdateRequest;
import com.minishop.entity.Category;
import com.minishop.service.CategoryService;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类接口。
 * <p>
 * 设计约定：不为了 REST 而 REST。
 * <ul>
 *   <li>所有查询用 GET，数据提交用 POST。</li>
 *   <li>不用 PUT、DELETE。浏览器、部分代理和调试工具对这两种方法支持不一致，统一 POST 更好排查。</li>
 *   <li>路径名直接写出动作：list / get / create / update / delete，看到地址就知道在干什么。</li>
 * </ul>
 * 当前接口：
 * <ul>
 *   <li>GET /api/categories/list</li>
 *   <li>GET /api/categories/get?id=</li>
 *   <li>POST /api/categories/create</li>
 *   <li>POST /api/categories/update</li>
 *   <li>POST /api/categories/delete</li>
 * </ul>
 * 旧的 REST 路径已经去掉。校验、404、软删除行为保持不变。
 * <p>
 * @RestController = @Controller + 返回值直接写成 HTTP 响应体。
 */
@RestController
// 这个类下面的接口路径都以 /api/categories 开头。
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
     * GET http://localhost:8080/api/categories/list
     * 没有分类时返回 []，HTTP 状态码仍是 200。
     *
     * @return 未删除分类的 JSON 数组
     */
    @GetMapping("/list")
    public List<Category> list() {
        // 把查询交给 Service。Controller 里不写 SQL，也不直接注入 Mapper。
        return categoryService.listActive();
    }

    /**
     * 按 id 查询一条分类。
     * <p>
     * GET http://localhost:8080/api/categories/get?id=3
     * 查询参数用 id，路径本身叫 get，表示「取一条」。
     * id 缺失或不是数字时，Spring 会返回 400。
     * <p>
     * 成功时返回完整分类 JSON。
     * 只返回 deleted = 0 的分类。id 不存在或已软删时，HTTP 404。
     *
     * @param id 查询参数里的分类 id
     * @return 未删除的完整分类
     */
    @GetMapping("/get")
    public Category get(@RequestParam("id") Long id) {
        // 是否存在、是否已软删，都由 Service 判断。
        return categoryService.getActiveById(id);
    }

    /**
     * 新增分类。
     * <p>
     * POST http://localhost:8080/api/categories/create
     * Body：{"name":"家居日用"}
     * <p>
     * @Valid 打开校验：name 为空或超过 50 字时返回 400。
     * 成功时返回新建后的分类 JSON，里面带数据库生成的 id。
     *
     * @param request 请求体，至少包含 name
     * @return 新建后的分类
     */
    @PostMapping("/create")
    public Category create(@Valid @RequestBody CategoryCreateRequest request) {
        return categoryService.create(request);
    }

    /**
     * 修改分类名称。
     * <p>
     * POST http://localhost:8080/api/categories/update
     * Body：{"id":3,"name":"家居生活"}
     * 不用 PUT。id 和 name 都在请求体里。
     * <p>
     * id 或 name 不合法时返回 400。
     * id 不存在或已删除时返回 404。
     * 成功时返回更新后的完整分类 JSON。
     *
     * @param request 请求体，包含 id 和 name
     * @return 更新后的分类
     */
    @PostMapping("/update")
    public Category update(@Valid @RequestBody CategoryUpdateRequest request) {
        // id 从请求体取出，再交给原来的修改逻辑。校验、404、软删除过滤都不变。
        return categoryService.update(request.getId(), request);
    }

    /**
     * 软删除分类。
     * <p>
     * POST http://localhost:8080/api/categories/delete
     * Body：{"id":3}
     * 不用 DELETE 方法。路径里的 delete 只是动作名，真正执行的是把 deleted 改成 1。
     * <p>
     * 成功时 HTTP 200，返回 {"id":3,"message":"分类已软删除"}。
     * id 不存在或已经删除时返回 404。
     *
     * @param request 请求体，包含 id
     * @return 含被删 id 的简单结果
     */
    @PostMapping("/delete")
    public Map<String, Object> delete(@Valid @RequestBody CategoryDeleteRequest request) {
        Long deletedId = categoryService.delete(request.getId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", deletedId);
        body.put("message", "分类已软删除");
        return body;
    }
}
