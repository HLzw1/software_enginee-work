package com.example.demo.controller;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import org.springframework.lang.NonNull;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * 配置跨域请求
     */
    @Override
    public void addCorsMappings(@NonNull CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:9876") // Vue开发服务器地址
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600); // 预检请求的缓存时间
    }

    @Override
    public void addViewControllers(@NonNull ViewControllerRegistry registry) {
        // 处理前端路由，确保SPA路由正常工作
        registry.addViewController("/").setViewName("forward:/index.html");
        registry.addViewController("/login").setViewName("forward:/index.html");
        registry.addViewController("/register").setViewName("forward:/index.html");
        registry.addViewController("/dashboard").setViewName("forward:/index.html");
        registry.addViewController("/password").setViewName("forward:/index.html");
        registry.addViewController("/person").setViewName("forward:/index.html");
    }

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        // 配置资源处理器，处理SPA路由
        registry.addResourceHandler("/**/*")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(@NonNull String resourcePath, @NonNull Resource location)
                            throws IOException {
                        Resource requestedResource = location.createRelative(resourcePath);
                        // 如果资源存在则返回，否则返回index.html用于SPA路由
                        return requestedResource.exists() && requestedResource.isReadable() ? requestedResource
                                : new ClassPathResource("static/index.html");
                    }
                });
    }
}

// package com.example.demo.controller;

// import org.springframework.context.annotation.Configuration;
// import org.springframework.core.io.ClassPathResource;
// import org.springframework.core.io.Resource;
// import org.springframework.web.servlet.config.annotation.CorsRegistry;
// import
// org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
// import
// org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
// import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
// import org.springframework.web.servlet.resource.PathResourceResolver;

// import java.io.IOException;
// import org.springframework.lang.NonNull;

// @Configuration
// public class WebMvcConfig implements WebMvcConfigurer {

// /**
// * 配置跨域请求
// */
// @Override
// public void addCorsMappings(@NonNull CorsRegistry registry) {
// registry.addMapping("/**")
// .allowedOrigins("http://localhost:9876") // Vue开发服务器地址
// .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
// .allowedHeaders("*")
// .allowCredentials(true)
// .maxAge(3600); // 预检请求的缓存时间
// }

// @Override
// public void addViewControllers(@NonNull ViewControllerRegistry registry) {
// // 处理前端路由，确保SPA路由正常工作
// registry.addViewController("/").setViewName("forward:/index.html");
// registry.addViewController("/login").setViewName("forward:/index.html");
// registry.addViewController("/register").setViewName("forward:/index.html");
// registry.addViewController("/dashboard").setViewName("forward:/index.html");
// registry.addViewController("/password").setViewName("forward:/index.html");
// registry.addViewController("/person").setViewName("forward:/index.html");
// }

// @Override
// public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
// // 配置资源处理器，处理SPA路由
// registry.addResourceHandler("/**/*")
// .addResourceLocations("classpath:/static/")
// .resourceChain(true)
// .addResolver(new PathResourceResolver() {
// @Override
// protected Resource getResource(@NonNull String resourcePath, @NonNull
// Resource location) throws IOException {
// Resource requestedResource = location.createRelative(resourcePath);
// // 如果资源存在则返回，否则返回index.html用于SPA路由
// return requestedResource.exists() && requestedResource.isReadable() ?
// requestedResource : new ClassPathResource("static/index.html");
// }
// });
// }
// }
