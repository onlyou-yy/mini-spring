package com.miniSpring;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

public class BeanDefinition {
    private String name;
    private Constructor<?> constructor;
    private Method postConstructMethod;
    private List<Field> autowiredFields;
    private Class<?> beanType;

    public BeanDefinition(Class<?> type) {
        this.beanType = type;
        Component componentAnnotation = type.getDeclaredAnnotation(Component.class);
        this.name = !componentAnnotation.name().isEmpty() ? componentAnnotation.name() : type.getSimpleName();
        try {
            this.constructor = type.getConstructor();
            this.postConstructMethod = Arrays.stream(type.getDeclaredMethods()).filter(m -> m.isAnnotationPresent(PostConstruct.class)).findFirst().orElse(null);
            this.autowiredFields = Arrays.stream(type.getDeclaredFields()).filter(f -> f.isAnnotationPresent(Autowired.class)).toList();
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
    }

    public String getName() {
        return this.name;
    }

    public Constructor<?> getConstructor() {
        return this.constructor;
    }

    public Method getPostConstructMethod() {
        return this.postConstructMethod;
    }

    public List<Field> getAutowiredFields() {
        return this.autowiredFields;
    }

    public Class<?> getBeanType() {
        return beanType;
    }
}
