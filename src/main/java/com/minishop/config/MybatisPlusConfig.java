package com.minishop.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis Plus 插件配置。
 * <p>
 * 分页不是 Mapper 自己拼 LIMIT，而是注册 PaginationInnerInterceptor。
 * 调用 selectPage 时，插件会根据数据库类型改写 SQL：
 * 先查当前页记录，再查符合条件的 total。
 * 这里指定 MySQL，因为本项目用的就是 MySQL。
 * <p>
 * 只有商品列表走分页。分类列表继续用 selectList 查全量。
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 注册分页插件。
     * 没有这个 Bean，Page 对象即使传进去，SQL 也不会自动分页，total 也会不准。
     *
     * @return 带 MySQL 分页能力的拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // DbType.MYSQL：按 MySQL 语法生成 LIMIT offset, size。
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
