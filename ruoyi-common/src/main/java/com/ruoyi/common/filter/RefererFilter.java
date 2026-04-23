package com.ruoyi.common.filter;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 防盗链过滤器
 *
 * @author ruoyi
 */
public class RefererFilter implements Filter
{
    /**
     * 允许的域名列表
     */
    public List<String> allowedDomains;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException
    {
        String domains = filterConfig.getInitParameter("allowedDomains");
        this.allowedDomains = Arrays.asList(domains.split(","));
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException
    {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String referer = req.getHeader("Referer");

        // Referer 为空通常是 APP、直接打开图片或其他非浏览器场景，直接放行。
        if (referer == null || referer.trim().isEmpty())
        {
            chain.doFilter(request, response);
            return;
        }

        // 反向代理场景下，同域名访问头像也应该直接放行，避免部署后域名未写入白名单导致头像 403。
        if (isSameHostRequest(req, referer))
        {
            chain.doFilter(request, response);
            return;
        }

        boolean allowed = false;
        for (String domain : allowedDomains)
        {
            String candidate = domain == null ? "" : domain.trim();
            if (!candidate.isEmpty() && referer.contains(candidate))
            {
                allowed = true;
                break;
            }
        }

        if (allowed)
        {
            chain.doFilter(request, response);
        }
        else
        {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied: Referer '" + referer + "' is not allowed");
        }
    }

    @Override
    public void destroy()
    {

    }

    private boolean isSameHostRequest(HttpServletRequest request, String referer)
    {
        try
        {
            URI refererUri = new URI(referer);
            String refererHost = normalizeHost(refererUri.getHost());
            String requestHost = normalizeHost(resolveRequestHost(request));
            return refererHost != null && refererHost.equalsIgnoreCase(requestHost);
        }
        catch (URISyntaxException e)
        {
            return false;
        }
    }

    private String resolveRequestHost(HttpServletRequest request)
    {
        String forwardedHost = request.getHeader("X-Forwarded-Host");
        if (forwardedHost != null && !forwardedHost.trim().isEmpty())
        {
            return forwardedHost.split(",")[0].trim();
        }

        String host = request.getHeader("Host");
        if (host != null && !host.trim().isEmpty())
        {
            return host;
        }

        return request.getServerName();
    }

    private String normalizeHost(String host)
    {
        if (host == null || host.trim().isEmpty())
        {
            return null;
        }

        String value = host.trim();
        int portIndex = value.indexOf(':');
        if (portIndex > -1)
        {
            value = value.substring(0, portIndex);
        }
        return value;
    }
}
