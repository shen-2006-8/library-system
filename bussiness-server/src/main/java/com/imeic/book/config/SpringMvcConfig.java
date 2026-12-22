package com.imeic.book.config;

import com.alibaba.fastjson.serializer.SerializerFeature;
import com.alibaba.fastjson.support.config.FastJsonConfig;
import com.alibaba.fastjson.support.spring.FastJsonHttpMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.multipart.commons.CommonsMultipartResolver;
import org.springframework.web.servlet.config.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * SpringMVC 配置类（替代 spring-mvc.xml）
 * 接口统一 /api 前缀；静态页面由容器默认 Servlet 提供，不再需要跨域配置
 */
@Configuration // 标识为配置类，替代传统的 XML 配置文件
@ComponentScan("com.imeic.book.controller") // 扫描 controller 包下的所有组件
@EnableWebMvc // 启用 Spring MVC 的注解驱动功能
@PropertySource("classpath:application.properties") // 加载配置文件
public class SpringMvcConfig implements WebMvcConfigurer { // 实现 WebMvcConfigurer 接口，自定义 MVC 配置

    @Value("${file.path}") // 从配置文件中读取文件上传路径
    private String uploadPath; // 存储文件上传路径的变量

    @org.springframework.beans.factory.annotation.Autowired // 拦截器需要刷新 RBAC 权限快照
    private com.imeic.book.service.PermissionService permissionService;

    /**
     * 配置 JSON 消息转换器（FastJson）
     * 用于处理请求和响应的 JSON 数据转换
     * 用于前后端格式转换
     */
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        // 创建 FastJson 消息转换器
        FastJsonHttpMessageConverter converter = new FastJsonHttpMessageConverter();
        FastJsonConfig fastJsonConfig = new FastJsonConfig();
        // 日期统一格式化成 yyyy-MM-dd HH:mm:ss，前端就不用自己处理 Date 对象
        fastJsonConfig.setDateFormat("yyyy-MM-dd HH:mm:ss");
        fastJsonConfig.setSerializerFeatures(
                SerializerFeature.WriteMapNullValue, // 输出空值字段
                SerializerFeature.WriteDateUseDateFormat // 日期格式化
        );
        converter.setFastJsonConfig(fastJsonConfig);
        List<MediaType> mediaTypes = new ArrayList<>();
        mediaTypes.add(MediaType.TEXT_HTML); // 支持HTML类型
        mediaTypes.add(MediaType.APPLICATION_JSON); // 支持JSON类型
        converter.setSupportedMediaTypes(mediaTypes); // 设置支持的媒体类型
        converter.setDefaultCharset(StandardCharsets.UTF_8); // 设置默认字符编码为UTF-8
        converters.add(converter); // 将转换器添加到转换器列表
    }

    /**
     * 配置文件上传解析器（最大 10MB）
     */
    @Bean
    public CommonsMultipartResolver multipartResolver() {
        CommonsMultipartResolver resolver = new CommonsMultipartResolver();
        resolver.setMaxUploadSize(10 * 1024 * 1024); // 设置最大上传文件大小为10MB
        resolver.setDefaultEncoding("UTF-8"); // 设置默认编码为UTF-8
        return resolver; // 返回配置好的文件上传解析器
    }


    /**
     * 静态资源：上传图片目录（不在 war 包里，所以用 file: 指向磁盘）
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = "file:" + uploadPath; // 设置静态资源位置为文件系统路径
        registry.addResourceHandler("/uploads/**") // 配置访问路径
                .addResourceLocations(location); // 配置实际资源位置
    }

    /**
     * 注册登录拦截器：除白名单外，/api/** 必须持有有效 HttpSession
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor(permissionService))
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/auth/register",
                        "/api/test/book",
                        // 健康检查：Render 探活与定时唤醒用，不需要登录
                        "/api/health"
                );
    }

    /**
     * 让 DispatcherServlet 把“自己处理不了的请求”交给容器默认 Servlet
     * 这样 index.html、assets/*.js、favicon.ico 这些静态文件才能被访问到
     */
    @Override
    public void configureDefaultServletHandling(DefaultServletHandlerConfigurer configurer) {
        configurer.enable();
    }
}
