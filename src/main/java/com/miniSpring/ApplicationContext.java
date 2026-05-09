package com.miniSpring;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Spring 只负责两件事，造对象和拿对象

/**
 * Spring 核心类，负责对象的管理，是一个对象的中心存储器
 */
public class ApplicationContext {

    public ApplicationContext(String packageName) throws IOException {
        initContext(packageName);
    }

    /**
     * ioc容器 {component名字: 实例}
     */
    private final Map<String, Object> ioc = new HashMap<>();
    /**
     * BeanDefinition的容器
     */
    private final Map<String, BeanDefinition> beanDefinitionMap = new HashMap<>();
    /**
     * 还没加载的对象,解决循环依赖问题
     */
    private final Map<String, Object> loadingIoc = new HashMap<>();

    /**
     * bean初始化钩子函数列表
     */
    private final List<BeanPostProcessor> beanPostProcessors = new ArrayList<>();

    /**
     * 初始化上下文，找出要造的对象、执行生命周期构钩子、进行依赖注入
     */
    public void initContext(String packageName) throws IOException {
        // 流的方式是一个个执行的，这种方式可能会在 createBean 获取bean时，bean还没加载导致无法获取到bean
//        scanPackage(packageName).stream().filter(this::scanCreate).map(this::wrapper).forEach(this::createBean);
        scanPackage(packageName).stream().filter(this::scanCreate).forEach(this::wrapper);
        initializeBeanPostProcessor();
        beanDefinitionMap.values().forEach(this::createBean);
    }

    private void initializeBeanPostProcessor() {
        List<BeanPostProcessor> list = beanDefinitionMap.values().stream()
                .filter(bd -> BeanPostProcessor.class.isAssignableFrom(bd.getBeanType()))
                .map(this::createBean)
                .map(BeanPostProcessor.class::cast)
                .toList();
        this.beanPostProcessors.addAll(list);
    }

    protected Object createBean(BeanDefinition beanDefinition) {
        String name = beanDefinition.getName();
        if (ioc.containsKey(name)) {
            return ioc.get(name);
        }
        if (loadingIoc.containsKey(name)) {
            return loadingIoc.get(name);
        }
        return doCreateBean(beanDefinition);
    }

    protected Object doCreateBean(BeanDefinition beanDefinition) {
        Constructor<?> constructor = beanDefinition.getConstructor();
        // 因为 createBean 是作为方法引用调用的，所以异常不能直接往上抛
        Object bean = null;
        try {
            bean = constructor.newInstance();
            loadingIoc.put(beanDefinition.getName(), bean);
            autowiredBean(bean, beanDefinition);
            bean = initializeBean(bean, beanDefinition);
            loadingIoc.remove(beanDefinition.getName());
            ioc.put(beanDefinition.getName(), bean);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return bean;
    }

    private Object initializeBean(Object bean, BeanDefinition beanDefinition) throws InvocationTargetException, IllegalAccessException {
        for (BeanPostProcessor beanPostProcessor : beanPostProcessors) {
            bean = beanPostProcessor.beforeInitializeBean(bean, beanDefinition.getName());
        }

        Method postConstructMethod = beanDefinition.getPostConstructMethod();
        if (postConstructMethod != null) {
            postConstructMethod.invoke(bean);
        }

        for (BeanPostProcessor beanPostProcessor : beanPostProcessors) {
            bean = beanPostProcessor.afterInitializeBean(bean, beanDefinition.getName());
        }
        return bean;
    }

    private void autowiredBean(Object bean, BeanDefinition beanDefinition) throws IllegalAccessException {
        for (Field autowriedField : beanDefinition.getAutowiredFields()) {
            autowriedField.setAccessible(true);
            autowriedField.set(bean, getBean(autowriedField.getType()));
        }
    }

    protected BeanDefinition wrapper(Class<?> type) {
        BeanDefinition beanDefinition = new BeanDefinition(type);
        if (beanDefinitionMap.containsKey(beanDefinition.getName())) {
            throw new RuntimeException("bean already exists");
        }
        beanDefinitionMap.put(beanDefinition.getName(), beanDefinition);
        return beanDefinition;
    }

    /**
     * 哪些类可以被加载
     *
     * @param type
     * @return
     */
    protected boolean scanCreate(Class<?> type) {
        return type.isAnnotationPresent(Component.class);
    }

    /**
     * 扫描
     *
     * @param packageName
     * @return
     */
    public List<Class<?>> scanPackage(String packageName) throws IOException {
        List<Class<?>> classList = new ArrayList<>();
        // packageName a.b.c -> a/b/c
        // resource 是一个目录
        URL resource = this.getClass().getClassLoader().getResource(packageName.replace(".", File.separator));
        Path path = Path.of(resource.getFile());
        // 递归遍历包
        Files.walkFileTree(path, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path absolutePath = file.toAbsolutePath();
                if (absolutePath.toString().endsWith(".class")) {
                    String replacePath = absolutePath.toString().replace(File.separator, ".");
                    String fullClassName = replacePath.substring(replacePath.indexOf(packageName), replacePath.length() - ".class".length());
                    System.out.println(String.format("scan Bean: %s", fullClassName));
                    try {
                        classList.add(Class.forName(fullClassName));
                    } catch (ClassNotFoundException e) {
                        throw new RuntimeException(e);
                    }
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return classList;
    }

    /**
     * 通过bean名字获取对象
     *
     * @param beanName
     * @return
     */
    public Object getBean(String beanName) {
        if (beanName == null) return null;
        // 是真的没有还是还没加载到？
        Object bean = ioc.get(beanName);
        if (bean != null) {
            return bean;
        }
        if (beanDefinitionMap.containsKey(beanName)) {
            return createBean(beanDefinitionMap.get(beanName));
        }
        return null;
    }

    /**
     * 通过bean类获取对象
     *
     * @param beanType
     * @return
     */
    public <T> T getBean(Class<T> beanType) {
        // 可以通过 beanType.getSimpleName() 再在 ioc 中获取就好，但是这样无法获取到Component中自定义的名字
        // 也可以便利 IOC 来获取
        // beanType.isAssignableFrom 是否可以赋值，该类、实现想用接口的类、父类型都可以
//        return this.ioc.values().stream().filter(bean -> beanType.isAssignableFrom(bean.getClass())).map(bean -> (T) bean).findAny().orElseGet(null);
        String beanName = this.beanDefinitionMap.values().stream()
                .filter(bean -> beanType.isAssignableFrom(bean.getBeanType()))
                .map(BeanDefinition::getName)
                .findFirst()
                .orElse(null);
        return (T) getBean(beanName);
    }

    /**
     * 通过bean类获取对象列表
     *
     * @param beanType
     * @return
     */
    public <T> List<T> getBeans(Class<T> beanType) {
//        return this.ioc.values().stream().filter(bean -> beanType.isAssignableFrom(bean.getClass())).map(bean -> (T) bean).toList();
        return this.beanDefinitionMap.values().stream()
                .filter(bean -> beanType.isAssignableFrom(bean.getBeanType()))
                .map(BeanDefinition::getName)
                .map(this::getBean)
                .map(m -> (T) m)
                .toList();
    }

}
