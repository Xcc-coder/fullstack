package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.dto.request.CategoryCreateRequest;
import com.minishop.dto.request.CategoryUpdateRequest;
import com.minishop.entity.Category;
import com.minishop.entity.Product;
import com.minishop.exception.BadRequestException;
import com.minishop.exception.CategoryNotFoundException;
import com.minishop.mapper.CategoryMapper;
import com.minishop.mapper.ProductMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 分类业务层。
 * <p>
 * Controller 不直接操作 Mapper，而是先调用 Service。
 * 当前有五件事：查出未删除分类列表、按 id 查一条、新增、按 id 修改名称、按 id 软删除。
 * 删除前会检查这个分类下还有没有未删除商品。还有商品时拒绝删除，避免商品挂在已经消失的分类上。
 * <p>
 * @Service 表示这是业务组件，Spring 启动时会创建它，并注入里面的 CategoryMapper 和 ProductMapper。
 */
@Service
public class CategoryService {

    /**
     * 分类 Mapper。
     * @Resource 按名字/类型从 Spring 容器里取出已经生成好的 Mapper 代理对象。
     * 不要自己 new CategoryMapper，接口本身也不能 new。
     */
    @Resource
    private CategoryMapper categoryMapper;

    /**
     * 商品 Mapper。删除分类前要数一下这个分类下还有多少未删除商品。
     */
    @Resource
    private ProductMapper productMapper;

    /**
     * 查询未删除的分类列表。
     * <p>
     * 对应接口要求：只返回 deleted = 0 的行。
     * LambdaQueryWrapper 用方法引用写条件，字段名写错会在编译期暴露，比字符串列名更安全。
     *
     * @return 未删除分类，按 id 从小到大排列；没有数据时返回空列表，不是 null
     */
    public List<Category> listActive() {
        // 组装查询条件：WHERE deleted = 0 ORDER BY id ASC
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        // 明确只查正常分类。实体上虽然有 @TableLogic，这里再写一次，是为了和接口要求对齐，读代码时一眼能看到。
        wrapper.eq(Category::getDeleted, 0);
        // 按主键升序，列表顺序稳定，方便对照数据库里的 id。
        wrapper.orderByAsc(Category::getId);
        // selectList 执行 SELECT。没有符合条件的行时，MyBatis Plus 返回空 ArrayList。
        return categoryMapper.selectList(wrapper);
    }

    /**
     * 按 id 查询一条未删除分类。
     * <p>
     * 只返回 deleted = 0 的行。id 不存在，或已经软删除时，抛出 CategoryNotFoundException，
     * 由 ApiExceptionAdvice 转成 HTTP 404。不要返回 null，否则调用方会以为查成功了。
     *
     * @param id 查询参数里的分类 id
     * @return 完整分类，含 name、时间、deleted
     */
    public Category getActiveById(Long id) {
        // selectById 会生成 SELECT ... WHERE id = ? AND deleted = 0
        // 因为实体上有 @TableLogic，已软删的行查出来是 null，和「id 不存在」走同一条失败路径。
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new CategoryNotFoundException(id);
        }
        // 再写一次 deleted 判断，是为了读代码时明确：这个接口绝不返回已删分类。
        // 正常情况下 @TableLogic 已经保证 deleted 是 0；如果以后有人关掉逻辑删除，这里还能挡住。
        if (category.getDeleted() != null && category.getDeleted() != 0) {
            throw new CategoryNotFoundException(id);
        }
        return category;
    }

    /**
     * 新增一条分类，并返回写入后的完整记录。
     * <p>
     * 步骤：
     * 1. 把分类名 trim 掉首尾空格。校验注解已经拦住全空格，这里再 trim，库里不会留下 "  食品  " 这种名字。
     * 2. 组装实体：只填 name 和 deleted=0。id、createdAt、updatedAt 交给数据库自增和默认时间。
     * 3. insert 之后，MyBatis Plus 会把自增主键填回实体的 id。
     * 4. 再按 id 查一次，把数据库生成的创建时间、更新时间一起返回给调用方。
     *
     * @param request 已经通过校验的请求体，里面至少有 name
     * @return 新建后的分类，包含数据库生成的 id
     */
    public Category create(CategoryCreateRequest request) {
        // trim：去掉用户输入前后的空格。"  家居日用  " 会存成 "家居日用"。
        String name = request.getName().trim();

        // 新建实体。不要把请求对象直接塞给 Mapper，避免把不该写的字段带进插入语句。
        Category category = new Category();
        category.setName(name);
        // 新分类默认未删除。表上也有 DEFAULT 0，这里显式写上，读代码时不用去翻表结构。
        category.setDeleted(0);

        // insert 执行 INSERT INTO category(name, deleted) ...
        // 主键是自增，插入成功后 category.getId() 就是新 id。
        categoryMapper.insert(category);

        // 再查一次：插入对象里的 createdAt / updatedAt 这时可能还是 null，
        // 因为这两个时间是数据库 DEFAULT CURRENT_TIMESTAMP 生成的。
        // selectById 会把整行读回来，返回结果就能带上时间和 deleted。
        return categoryMapper.selectById(category.getId());
    }

    /**
     * 按 id 修改未删除分类的名称，并返回更新后的完整记录。
     * <p>
     * 找不到、或已经逻辑删除时，抛出 CategoryNotFoundException，由全局处理转成 404。
     * 不能在更新 0 行之后还返回成功。
     *
     * @param id      请求体里的分类 id
     * @param request 已经通过校验的请求体，里面有 id 和 name
     * @return 更新后的分类，含最新的 updatedAt
     */
    public Category update(Long id, CategoryUpdateRequest request) {
        // 先确认目标存在且未删除。
        // 实体上有 @TableLogic，selectById 会自动加上 deleted = 0。
        // 所以：id 不存在，或 deleted 已经是 1，这里都会得到 null。
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new CategoryNotFoundException(id);
        }

        // trim 后再写入，规则和新增保持一致。
        String name = request.getName().trim();

        // 只准备要改的字段。MyBatis Plus 默认策略是：实体里为 null 的字段不写进 UPDATE。
        // 所以这里只 set id 和 name，不会把 createdAt、deleted 改成空。
        Category toUpdate = new Category();
        toUpdate.setId(id);
        toUpdate.setName(name);

        // updateById 执行 UPDATE category SET name = ? WHERE id = ? AND deleted = 0
        // 返回值是影响行数。正常情况是 1；如果并发期间这条被删了，可能是 0。
        int rows = categoryMapper.updateById(toUpdate);
        if (rows == 0) {
            // 更新没有落到任何未删除行，同样按「找不到」处理，不要静默成功。
            throw new CategoryNotFoundException(id);
        }

        // 再查一次，把表上 ON UPDATE CURRENT_TIMESTAMP 刷新后的 updatedAt 读回来。
        return categoryMapper.selectById(id);
    }

    /**
     * 按 id 软删除一条未删除分类。
     * <p>
     * 软删除的意思：不执行 SQL 的 DELETE FROM，只把 deleted 从 0 改成 1。
     * 行还留在表里，但列表接口只查 deleted = 0，所以删完后这条不会再出现。
     * <p>
     * 找不到、或已经是 deleted = 1 时，抛出 CategoryNotFoundException，最终 HTTP 404。
     * 再删同一个 id 也会 404，因为第二次已经找不到未删除行。
     * 分类下还有未删除商品时，抛出 BadRequestException，最终 HTTP 400。
     *
     * @param id 要删除的分类 id
     * @return 被软删除的分类 id，方便调用方确认删的是哪一条
     */
    public Long delete(Long id) {
        // 先确认目标存在且未删除。
        // @TableLogic 会让 selectById 自动加上 deleted = 0。
        // id 不存在，或已经删过，这里都是 null。
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new CategoryNotFoundException(id);
        }

        // 只统计未删除商品。实体上有 @TableLogic，selectCount 会自动加上 deleted = 0。
        // 如果这里放行，商品的 category_id 还指向这条分类，列表上分类名会对不上，以后按分类筛选也会漏数据。
        LambdaQueryWrapper<Product> productWrapper = new LambdaQueryWrapper<>();
        productWrapper.eq(Product::getCategoryId, id);
        Long productCount = productMapper.selectCount(productWrapper);
        if (productCount != null && productCount > 0) {
            throw new BadRequestException("该分类下还有商品，不能删除");
        }

        // deleteById 在有 @TableLogic 时，不会生成 DELETE FROM category WHERE id = ?。
        // MyBatis Plus 会改写成：UPDATE category SET deleted = 1 WHERE id = ? AND deleted = 0。
        // 这就是软删除，和表设计、列表只查 deleted = 0 保持一致。
        int rows = categoryMapper.deleteById(id);
        if (rows == 0) {
            // 并发期间这条可能刚被别人删掉。影响行数为 0 时同样按找不到处理，不要假装成功。
            throw new CategoryNotFoundException(id);
        }

        // 成功时把 id 交回给 Controller。删除接口不需要再返回整行，因为列表里已经看不到它。
        return id;
    }
}
