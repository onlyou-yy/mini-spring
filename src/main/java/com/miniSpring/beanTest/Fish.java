package com.miniSpring.beanTest;

import com.miniSpring.Autowired;
import com.miniSpring.Component;

@Component(name = "littleFish")
public class Fish {
    public String name = "fish";
    @Autowired
    public Cat master;
}
