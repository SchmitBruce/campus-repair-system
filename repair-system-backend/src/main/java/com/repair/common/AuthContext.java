package com.repair.common;

/**
 * 当前请求的登录用户上下文（基于 ThreadLocal，线程内共享）。
 * 必须在请求处理完成后调用 clear()，避免线程池复用导致身份串号。
 */
public final class AuthContext {

    private static final ThreadLocal<AuthContext> HOLDER = new ThreadLocal<>();

    private final Long userId;
    private final String role;

    private AuthContext(Long userId, String role) {
        this.userId = userId;
        this.role = role;
    }

    /**
     * 写入当前请求的用户身份
     */
    public static void set(Long userId, String role) {
        HOLDER.set(new AuthContext(userId, role));
    }

    public static Long getUserId() {
        AuthContext ctx = HOLDER.get();
        return ctx == null ? null : ctx.userId;
    }

    public static String getRole() {
        AuthContext ctx = HOLDER.get();
        return ctx == null ? null : ctx.role;
    }

    /**
     * 清理当前线程的上下文
     */
    public static void clear() {
        HOLDER.remove();
    }
}
