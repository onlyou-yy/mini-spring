package com.miniSpring.beanTest;

import com.miniSpring.BeanPostProcessor;
import com.miniSpring.Component;

@Component
public class MyBeanInitPostProcessor implements BeanPostProcessor {

    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        System.out.printf("%s 初始化完成 %n", beanName);
        return bean;
    }
}
