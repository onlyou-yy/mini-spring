package com.miniSpring.beanTest;

import com.miniSpring.Autowired;
import com.miniSpring.Component;
import com.miniSpring.PostConstruct;

@Component
public class Cat {
    public String name = "Tom";
    @Autowired
    private Fish food;

    @PostConstruct
    public void say() {
        System.out.printf("i has food: %s%n", "fish");
        System.out.printf("my food name is: %s%n", food.name);
        System.out.printf("the food master is:%s%n", food.master.name);
    }
}
