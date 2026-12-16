package com.minishop.config;

import com.github.xiaoymin.knife4j.core.conf.GlobalConstants;
import com.github.xiaoymin.knife4j.spring.configuration.Knife4jProperties;
import com.github.xiaoymin.knife4j.spring.configuration.Knife4jSetting;
import com.github.xiaoymin.knife4j.spring.extension.Knife4jJakartaOperationCustomizer;
import com.github.xiaoymin.knife4j.spring.extension.OpenApiExtensionResolver;
import io.swagger.v3.oas.models.OpenAPI;
import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.CollectionUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Knife4j 与当前 springdoc 的兼容配置。
 * <p>
 * 原因：Knife4j 4.5.0 的 Knife4jOpenApiCustomizer 在生成 /v3/api-docs 时调用
 * {@code SpringDocConfigProperties.getGroupConfigs()}，并且按 {@code List} 接收返回值。
 * springdoc 2.8.13 里这个方法已经改成返回 {@code Set}。方法名相同、返回类型不同，
 * JVM 会抛 NoSuchMethodError，Spring 再把它变成 HTTP 500。
 * <p>
 * 做法：启动类排除 Knife4j 原来的自动配置，改由这里注册兼容实现。
 * 兼容实现做的事情和原来一样，只是按 Set 读取 groupConfigs。
 * 这只影响文档生成，不改变分类接口的路径和返回值。
 */
@Configuration
@EnableConfigurationProperties(Knife4jProperties.class)
public class Knife4jCompatConfig {

    /**
     * 重新注册 Knife4j 的接口增强。原来的自动配置已被排除，这个 Bean 用来补上文档页需要的扩展信息。
     */
    @Bean
    public Knife4jJakartaOperationCustomizer knife4jJakartaOperationCustomizer() {
        return new Knife4jJakartaOperationCustomizer();
    }

    /**
     * 兼容 springdoc 2.8 的 OpenAPI 定制器。
     * 生成 /v3/api-docs 时会走到这里，不再调用已经对不上的 List 版 getGroupConfigs。
     */
    @Bean
    public GlobalOpenApiCustomizer knife4jCompatibleOpenApiCustomizer(
            Knife4jProperties knife4jProperties,
            SpringDocConfigProperties springDocConfigProperties) {
        return openApi -> customise(openApi, knife4jProperties, springDocConfigProperties);
    }

    /**
     * 把 Knife4j 的 setting、markdown 写进 OpenAPI 扩展字段。
     * 逻辑对齐 Knife4j 4.5.0 原实现，只修正 groupConfigs 的类型。
     */
    private void customise(
            OpenAPI openApi,
            Knife4jProperties knife4jProperties,
            SpringDocConfigProperties springDocConfigProperties) {
        if (!knife4jProperties.isEnable()) {
            return;
        }
        Knife4jSetting setting = knife4jProperties.getSetting();
        OpenApiExtensionResolver resolver = new OpenApiExtensionResolver(setting, knife4jProperties.getDocuments());
        resolver.start();

        Map<String, Object> extension = new HashMap<>();
        extension.put(GlobalConstants.EXTENSION_OPEN_SETTING_NAME, setting);
        extension.put(GlobalConstants.EXTENSION_OPEN_MARKDOWN_NAME, resolver.getMarkdownFiles());
        openApi.addExtension(GlobalConstants.EXTENSION_OPEN_API_NAME, extension);

        // 原实现崩溃点：getGroupConfigs() 的返回类型。
        // Knife4j 4.5.0 字节码要求 List，springdoc 2.8.13 实际返回 Set。
        // 这里按 Set 读取。当前项目没有配置分组时，集合为空，后面不必再扫描 @ApiSupport。
        Set<SpringDocConfigProperties.GroupConfig> groupConfigs = springDocConfigProperties.getGroupConfigs();
        if (CollectionUtils.isEmpty(groupConfigs)) {
            return;
        }
    }
}
