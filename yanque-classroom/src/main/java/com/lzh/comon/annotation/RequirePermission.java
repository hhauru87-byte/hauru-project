package com.lzh.comon.annotation;

import com.lzh.comon.enums.Logical;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明访问 Controller 类或方法所需的权限编码。
 *
 * <p>权限拦截器会读取该注解，并使用当前登录用户的角色权限集合进行判断。
 * 方法注解优先于类注解，推荐优先标注在具体接口方法上。</p>
 */
@Documented
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface RequirePermission {

    /**
     * 所需权限编码，必须与 {@code sys_permission.permission_code} 保持一致。
     */
    String[] value();

    /**
     * 声明多个权限时的判断关系，默认要求全部拥有。
     */
    Logical logical() default Logical.ALL;
}
