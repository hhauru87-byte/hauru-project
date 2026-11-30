package com.lzh.comon.enums;

/**
 * 多个权限编码之间的判断关系。
 */
public enum Logical {

    /** 必须同时拥有注解中声明的全部权限。 */
    ALL,

    /** 拥有注解中任意一个权限即可。 */
    ANY
}
