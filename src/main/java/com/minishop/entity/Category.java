package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品分类实体，对应数据库表 category。
 * <p>
 * 实体类和表字段一一对应：表里有什么列，这里就有什么属性。
 * 数据库是下划线命名（created_at），Java 是驼峰（createdAt）。
 * application.yml 里打开了 map-underscore-to-camel-case，MyBatis Plus 会自动对上。
 * <p>
 * 这一步只读列表，所以实体先把查询会用到的字段写全，不额外加表里没有的字段。
 */
@Data
// 告诉 MyBatis Plus：这个类对应哪一张表。不写的话它会按类名去猜表名。
@TableName("category")
public class Category {

    /**
     * 主键。对应表字段 id。
     * AUTO 表示插入时由 MySQL 自增生成，Java 这边不用自己填。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 分类名。对应表字段 name，最长 50 个字符。
     */
    private String name;

    /**
     * 创建时间。对应表字段 created_at。
     * 插入时数据库有 DEFAULT CURRENT_TIMESTAMP，这一步只查询，不会在 Java 里改它。
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间。对应表字段 updated_at。
     * 表上有 ON UPDATE CURRENT_TIMESTAMP，行被更新时数据库会自动改这个时间。
     */
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记。对应表字段 deleted：0 正常，1 已删。
     * <p>
     * @TableLogic 的作用：调用 MyBatis Plus 的查询时，会自动加上 deleted = 0。
     * 所以 GET /api/categories 即使不手写 WHERE，也不会把已删分类查出来。
     * Service 里仍会再写一次 deleted = 0，方便对照「接口要求查未删除列表」这句话。
     */
    @TableLogic
    private Integer deleted;
}
