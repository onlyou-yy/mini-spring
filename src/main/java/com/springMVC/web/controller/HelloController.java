package com.springMVC.web.controller;

import com.miniSpring.Component;
import com.springMVC.*;
import com.springMVC.web.vo.UserVO;

@Controller
@Component
@RequestMapping("/hello")
public class HelloController {
    @RequestMapping("/text")
    public String text() {
        return "hello";
    }

    @RequestMapping("/html")
    public String html(@Param("name") String name, @Param("age") Integer age) {
        return String.format("<h2>name: %s age: %s</h2>", name, age);
    }

    @RequestMapping("/json")
    @ResponseBody
    public UserVO json(@Param("name") String name, @Param("age") Integer age) {
        UserVO user = new UserVO();
        user.setName(name);
        user.setAge(age);
        return user;
    }

    @RequestMapping("/local")
    public ModelAndView local(@Param("name") String name, @Param("age") Integer age) {
        ModelAndView modelAndView = new ModelAndView();
        modelAndView.setView("index.html");
        modelAndView.getContext().put("name", name);
        modelAndView.getContext().put("age", age.toString());
        return modelAndView;
    }

}
