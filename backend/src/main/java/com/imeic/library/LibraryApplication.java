package com.imeic.library;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Spring Boot应用程序的主启动类
 * 该类使用了多个注解来配置应用程序
 */
@SpringBootApplication // 标记该类为Spring Boot应用程序的主启动类，自动配置Spring和组件扫描
@MapperScan("com.imeic.library.mapper") // 扫描指定包下的MyBatis Mapper接口
@EnableScheduling // 启动Spring的定时任务功能
public class LibraryApplication {
    /**
     * 程序的入口方法
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        // 使用SpringApplication.run方法启动Spring Boot应用程序
        SpringApplication.run(LibraryApplication.class, args);
    }
}
