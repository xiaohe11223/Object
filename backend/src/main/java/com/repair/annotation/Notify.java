package com.repair.annotation;

import java.lang.annotation.*;

/**
 * 通知注解，用于标记需要发送WebSocket消息的方法
 * 自定义注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Notify {
    /**
     * 消息类型
     */
    String type() default "";

    /**
     * 目标用户角色
     */
    String[] roles() default {};

    /**
     * 消息内容模板
     */
    String message() default "";
}