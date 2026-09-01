package cn.iocoder.yudao.framework.security.config.filter;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 安全头部过滤器
 *
 * 添加以下安全头部：
 * - X-Content-Type-Options: nosniff (防止 MIME 类型嗅探)
 * - X-Frame-Options: SAMEORIGIN (允许同源 iframe 嵌入，用于 H2 控制台和 GeoServer 预览)
 * - X-XSS-Protection: 1; mode=block (启用 XSS 过滤)
 * - Content-Security-Policy: default-src 'self' (限制资源加载来源)
 * - Referrer-Policy: strict-origin-when-cross-origin (控制 Referrer 信息)
 * - Permissions-Policy: 限制浏览器功能访问
 *
 * @author Biodiversity System
 */
@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    private static final String X_CONTENT_TYPE_OPTIONS = "nosniff";
    private static final String X_FRAME_OPTIONS = "SAMEORIGIN";
    private static final String X_XSS_PROTECTION = "1; mode=block";
    private static final String CONTENT_SECURITY_POLICY = "default-src 'self'; script-src 'self' 'unsafe-inline' 'unsafe-eval' *.googleapis.com *.gstatic.com *.geoserver.org *.openstreetmap.org; style-src 'self' 'unsafe-inline' *.googleapis.com; font-src 'self' *.gstatic.com data:; img-src 'self' data: blob: *; connect-src 'self' *; frame-src *;";
    private static final String REFERRER_POLICY = "strict-origin-when-cross-origin";
    private static final String PERMISSIONS_POLICY = "geolocation=(), microphone=(), camera=()";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // X-Content-Type-Options: 防止 MIME 类型嗅探攻击
        response.setHeader("X-Content-Type-Options", X_CONTENT_TYPE_OPTIONS);

        // X-Frame-Options: 防止点击劫持攻击，允许同源嵌入 (用于 H2 控制台和 GeoServer WMS 预览)
        response.setHeader("X-Frame-Options", X_FRAME_OPTIONS);

        // X-XSS-Protection: 启用浏览器内置 XSS 过滤器
        response.setHeader("X-XSS-Protection", X_XSS_PROTECTION);

        // Content-Security-Policy: 限制资源加载来源，防止 XSS 和数据注入
        // 注意：为了支持 GeoServer 和地图服务，需要放宽部分限制
        response.setHeader("Content-Security-Policy", CONTENT_SECURITY_POLICY);

        // Referrer-Policy: 控制 Referrer 头的信息泄露
        response.setHeader("Referrer-Policy", REFERRER_POLICY);

        // Permissions-Policy: 限制浏览器功能访问
        response.setHeader("Permissions-Policy", PERMISSIONS_POLICY);

        filterChain.doFilter(request, response);
    }
}
