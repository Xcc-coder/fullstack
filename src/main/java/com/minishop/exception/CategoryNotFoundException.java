package com.minishop.exception;

/**
 * 分类不存在，或已经逻辑删除时抛出的业务异常。
 * <p>
 * 为什么要单独做一个异常，而不是返回 null 或空对象：
 * <ul>
 *   <li>按 id 查询、修改、删除时，如果找不到未删除分类，必须明确失败，不能假装成功。</li>
 *   <li>已经软删除的分类再查、再删，也走这个异常，对应 HTTP 404。</li>
 *   <li>Service 只负责判断「有没有这条未删除分类」，不负责拼 HTTP 响应。</li>
 *   <li>后面的 ApiExceptionAdvice 会抓住这个异常，转成 404 JSON。</li>
 * </ul>
 */
public class CategoryNotFoundException extends RuntimeException {

    /**
     * @param id 调用方传来的分类 id，写进异常消息，方便自测时对照路径参数
     */
    public CategoryNotFoundException(Long id) {
        // 把原因说清楚：可能是 id 根本不存在，也可能是 deleted 已经是 1。
        super("分类不存在或已删除，id=" + id);
    }
}
