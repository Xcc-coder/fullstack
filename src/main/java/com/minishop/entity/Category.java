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
 * 列表、按 id 查询、新增、修改、软删除都会用到这个实体。字段和表保持一一对应，不额外加表里没有的字段。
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
     * 新增时 Java 可以不填这个字段，数据库 DEFAULT CURRENT_TIMESTAMP 会自动写入。
     * 插入后再按 id 查一次，返回结果里就能带上这个时间。
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间。对应表字段 updated_at。
     * 新增时同样可以不填，数据库会写入当前时间。
     * 表上有 ON UPDATE CURRENT_TIMESTAMP。修改分类名成功后，数据库会自动刷新这个时间。
     * Service 更新后再按 id 查一次，返回结果里就能看到新的 updatedAt。
     */
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记。对应表字段 deleted：0 正常，1 已删。
     * <p>
     * @TableLogic 的作用有两层：
     * 1. 查询时自动加上 deleted = 0，所以列表和按 id 查找都看不到已删分类。
     * 2. 调用 deleteById 时，不会物理 DELETE，而是 UPDATE 把 deleted 改成 1。
     * Service 列表方法里仍会再写一次 deleted = 0，方便对照「接口要求查未删除列表」这句话。
     */
    @TableLogic
    private Integer deleted;
}
