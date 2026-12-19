package com.minishop.exception;

/**
 * 角色不存在，或已经逻辑删除时抛出的业务异常。
 * <p>
 * 管理端按 id 查询、修改、删除角色时走这里，最终 HTTP 404。
 * 给用户分配角色时，如果某个 roleId 无效，用 BadRequestException 说明「角色不存在」，
 * 因为那是请求体里的数据问题，不是「当前要操作的这条角色找不到」。
 */
public class RoleNotFoundException extends RuntimeException {

    /**
     * @param id 调用方传来的角色 id
     */
    public RoleNotFoundException(Long id) {
        super("角色不存在或已删除，id=" + id);
    }
}
