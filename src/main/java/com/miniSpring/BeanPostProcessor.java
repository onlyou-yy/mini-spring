package com.miniSpring;

/**
 * 实现该类可以在bean初始化前后做操作
 */
public interface BeanPostProcessor {
    default Object beforeInitializeBean(Object bean, String beanName) {
        return bean;
    }

    default Object afterInitializeBean(Object bean, String beanName) {
        return bean;
    }
}
