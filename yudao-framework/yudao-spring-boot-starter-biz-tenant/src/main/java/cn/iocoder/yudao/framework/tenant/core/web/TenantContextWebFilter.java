package cn.iocoder.yudao.framework.tenant.core.web;

import cn.iocoder.yudao.framework.tenant.core.context.TenantContextHolder;
import cn.iocoder.yudao.framework.web.core.util.WebFrameworkUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 多租户 Context Web 过滤器
 * 将请求 Header 中的 tenant-id 解析出来，添加到 {@link TenantContextHolder} 中，这样后续的 DB 等操作，可以获得到租户编号。
 *
 * @author 芋道源码
 */
public class TenantContextWebFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 设置：从 Header 读取租户编号；若为空，则默认使用租户 1（公共站点）
        Long tenantId = WebFrameworkUtils.getTenantId(request);
        if (tenantId == null) {
            tenantId = 1L;
        }
        String uri = request.getRequestURI();
        boolean websiteApi = uri != null && uri.startsWith("/app-api/");
        TenantContextHolder.setTenantId(tenantId);
        // 对网站公开接口，忽略 DB 多租户拦截，由业务 SQL 自行限定 tenant_id=1
        TenantContextHolder.setIgnore(websiteApi);
        try {
            chain.doFilter(request, response);
        } finally {
            // 清理
            TenantContextHolder.clear();
        }
    }

}
