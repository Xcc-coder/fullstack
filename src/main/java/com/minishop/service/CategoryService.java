package com.minishop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.entity.Category;
import com.minishop.mapper.CategoryMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 分类业务层。
 * <p>
 * Controller 不直接操作 Mapper，而是先调用 Service。
 * 这一步业务很薄：只查出未删除的分类列表。以后如果要「分类下还有上架商品才能展示」，
 * 规则写在这里，不要堆到 Controller 里。
 * <p>
 * @Service 表示这是业务组件，Spring 启动时会创建它，并注入里面的 CategoryMapper。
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
}
