package com.imeic.library.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解：标注在 Controller 方法上，由切面记录关键操作留痕。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {

    /** 操作动作编码，如 book:add / user:manage */
    String action();

    /** 操作对象类型，如 Book / User */
    String targetType() default "";
}
