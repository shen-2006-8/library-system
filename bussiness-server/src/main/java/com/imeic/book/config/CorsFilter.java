package com.imeic.book.config;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 跨域过滤器（javax 写法，Spring 5.3 + Tomcat 9 环境）。
 *
 * 为什么必须有它：
 *   前端在 https://<用户名>.github.io，后端在 https://<服务名>.onrender.com，属于「跨站」请求。
 *   本系统用 HttpSession + JSESSIONID 认证，浏览器必须带凭据（credentials），
 *   而带凭据时浏览器禁止 Access-Control-Allow-Origin: *，只能逐个域名回显 Origin。
 *
 * 允许的来源（按优先级）：
 *   1. 环境变量 CORS_ALLOWED_ORIGINS，多个域名用英文逗号分隔，
 *      例如 https://zhangsan.github.io,https://library.example.com
 *   2. 通配：任意 https://<xxx>.github.io（GitHub Pages 默认域名，逐个回显 Origin，不是 *）
 *   3. 本机开发：http://localhost:5173 / http://127.0.0.1:5173
 *
 * 预检（OPTIONS）在这里直接 200 返回，不再进 DispatcherServlet 和登录拦截器，
 * 所以 /api/auth/login 这类需要登录前访问的接口不会被拦。
 */
public class CorsFilter implements Filter {

    private static final String ENV_ALLOWED_ORIGINS = "CORS_ALLOWED_ORIGINS";

    /** 显式允许的来源（已去掉末尾斜杠） */
    private final Set<String> allowedOrigins = new LinkedHashSet<>();

    /** 是否允许所有 *.github.io（GitHub Pages 项目站默认域名） */
    private boolean allowGithubPages = true;

    private static final String GITHUB_PAGES_PATTERN = "^https://[a-zA-Z0-9-]+\\.github\\.io$";

    @Override
    public void init(FilterConfig filterConfig) {
        String raw = System.getenv(ENV_ALLOWED_ORIGINS);
        if (raw == null || raw.trim().isEmpty()) {
            raw = System.getProperty("cors.allowed.origins");
        }
        if (raw != null) {
            for (String item : raw.split(",")) {
                String origin = normalize(item);
                if (!origin.isEmpty()) {
                    allowedOrigins.add(origin);
                }
            }
        }
        // 本地开发默认放行
        allowedOrigins.add("http://localhost:5173");
        allowedOrigins.add("http://127.0.0.1:5173");

        // 需要收紧到具体仓库时，设置 CORS_ALLOWED_ORIGINS 并把这个开关关掉即可
        String strict = System.getenv("CORS_STRICT");
        if ("true".equalsIgnoreCase(strict)) {
            allowGithubPages = false;
        }
    }

    private static String normalize(String origin) {
        if (origin == null) {
            return "";
        }
        String value = origin.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private boolean isAllowed(String origin) {
        String value = normalize(origin);
        if (value.isEmpty()) {
            return false;
        }
        if (allowedOrigins.contains(value)) {
            return true;
        }
        return allowGithubPages && value.matches(GITHUB_PAGES_PATTERN);
    }

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String origin = request.getHeader("Origin");
        if (isAllowed(origin)) {
            // 带凭据的跨域：只能回显具体来源，绝不能写 "*"
            response.setHeader("Access-Control-Allow-Origin", origin);
            response.setHeader("Access-Control-Allow-Credentials", "true");
            response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            response.setHeader("Access-Control-Allow-Headers", "Content-Type, X-Requested-With, Authorization");
            response.setHeader("Access-Control-Max-Age", "3600");
            // 告诉浏览器/CDN：响应随 Origin 变化，不能被缓存污染
            response.setHeader("Vary", "Origin");
        }

        // 预检请求直接结束，避免 Session 校验把 OPTIONS 拦成 401
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        allowedOrigins.clear();
    }
}
