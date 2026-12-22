package com.imeic.book.config;

import org.springframework.web.filter.CharacterEncodingFilter;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

import javax.servlet.Filter;

/**
 * Web容器初始化类
 * 替代web.xml
 */
public class WebAppInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    /**
     * 加载Spring核心配置
     * 该方法用于返回Spring核心配置类的数组，这些配置类定义了Spring应用上下文的基础配置
     * @return 返回包含Spring核心配置的Class数组，这里返回SpringConfig.class作为核心配置类
     */
    @Override
    protected Class<?>[] getRootConfigClasses() {
    // 返回Spring核心配置类数组，这里只配置了SpringConfig一个配置类
        return new Class[]{SpringConfig.class};
    }

    /**
     * 加载SpringMVC配置
     * 该方法用于获取Servlet配置类的数组，这里指定了SpringMvcConfig作为配置类
     * 这是DispatcherServlet初始化过程中的一个关键步骤，用于配置SpringMVC框架
     *
     * @return 返回一个包含SpringMvcConfig.class的数组，表示使用该类作为SpringMVC的配置类
     */
    @Override
    protected Class<?>[] getServletConfigClasses() {
    // 返回SpringMvcConfig配置类的数组，用于初始化DispatcherServlet
        return new Class[]{SpringMvcConfig.class};
    }

    /**
     * 配置DispatcherServlet的映射路径
     * 该方法重写自WebMvcConfigurerAdapter类，用于定义DispatcherServlet的URL映射规则
     * 这里将DispatcherServlet映射到根路径"/"，表示所有请求都将由DispatcherServlet处理
     *
     * @return 返回一个字符串数组，包含DispatcherServlet需要处理的URL模式
     *         这里返回"/"表示拦截所有请求
     */
    @Override
    protected String[] getServletMappings() {
    // 返回一个包含根路径"/"的字符串数组
    // 这样配置后，所有进入应用程序的请求都会被DispatcherServlet处理
        return new String[]{"/"};
    }

    /**
     * 配置过滤器
     * 该方法用于配置Servlet容器中的过滤器
     * @return 返回一个过滤器数组，这里配置了字符编码过滤器与跨域过滤器
     */
    @Override
    protected Filter[] getServletFilters() {
        // 字符编码过滤器
        CharacterEncodingFilter encodingFilter = new CharacterEncodingFilter();
        encodingFilter.setEncoding("UTF-8");
        encodingFilter.setForceEncoding(true);

        // 跨域过滤器：GitHub Pages（前端）→ Render（后端）带 Cookie 请求的关键
        // 放在最外层，保证预检请求和 401 响应也带上 CORS 头
        CorsFilter corsFilter = new CorsFilter();

        return new Filter[]{encodingFilter, corsFilter};
    }
}
