package com.repair.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.repair.common.AuthContext;
import com.repair.common.RequireRole;
import com.repair.common.Result;
import com.repair.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 统一 JWT 鉴权与角色权限拦截器。
 * 校验顺序：非控制器请求/预检放行 → 解析 Token → 校验 @RequireRole。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 静态资源等非控制器方法直接放行
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        // 放行 CORS 预检请求
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return writeError(response, 401, "未登录或Token已过期");
        }

        Claims claims;
        try {
            claims = jwtUtil.parseToken(authHeader.substring(7));
        } catch (Exception e) {
            // 签名不合法或已过期
            return writeError(response, 401, "未登录或Token已过期");
        }

        Object userIdClaim = claims.get("userId");
        if (userIdClaim == null) {
            return writeError(response, 401, "未登录或Token已过期");
        }
        Long userId = Long.valueOf(userIdClaim.toString());
        Object roleClaim = claims.get("role");
        String role = roleClaim == null ? null : roleClaim.toString();

        // 角色校验先于上下文写入，避免 preHandle 返回 false 时 afterCompletion 不执行
        // 导致 ThreadLocal 残留身份信息
        HandlerMethod handlerMethod = (HandlerMethod) handler;
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            // 方法上未标注时回退到类上的注解
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && requireRole.value().length > 0 && !matchRole(requireRole.value(), role)) {
            return writeError(response, 403, "无权限执行此操作");
        }

        AuthContext.set(userId, role);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 线程复用场景下必须清理，防止身份信息泄漏到后续请求
        AuthContext.clear();
    }

    /**
     * 判断当前角色是否在允许列表中
     */
    private boolean matchRole(String[] allowedRoles, String role) {
        if (role == null) {
            return false;
        }
        for (String allowed : allowedRoles) {
            if (allowed.equals(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 输出统一格式的 JSON 错误响应并中断请求
     */
    private boolean writeError(HttpServletResponse response, int code, String message) throws Exception {
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
        return false;
    }
}
