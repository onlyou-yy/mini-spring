package com.springMVC;

import com.alibaba.fastjson2.JSONObject;
import com.miniSpring.BeanPostProcessor;
import com.miniSpring.Component;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class DispatcherServlet extends HttpServlet implements BeanPostProcessor {


    private static final Pattern PATTERN = Pattern.compile("%\\{(.*?)\\}%");

    /**
     * key是请求路径
     */
    private Map<String, WebHandler> handlerMap = new HashMap<String, WebHandler>();

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        WebHandler handler = findHandler(req);
        if (handler == null) {
            resp.setContentType("text/html;charset=utf-8");
            resp.setStatus(404);
            resp.getWriter().write("<h1>404</h1>");
            return;
        }
        try {
            Object controllerBean = handler.getControllerBean();
            Object[] args = resolveArgs(req, handler.getMethod());
            Object result = handler.getMethod().invoke(controllerBean, args);
            switch (handler.getResultType()) {
                case HTML -> {
                    resp.setContentType("text/html;charset=utf-8");
                    resp.getWriter().write(result.toString());
                }
                case JSON -> {
                    resp.setContentType("application/json;charset=utf-8");
                    resp.getWriter().write(JSONObject.toJSONString(result));
                }
                case LOCAL -> {
                    ModelAndView mv = (ModelAndView) result;
                    String view = mv.getView();
                    InputStream resourceAsStream = this.getClass().getClassLoader().getResourceAsStream(view);
                    try (resourceAsStream) {
                        String html = new String(resourceAsStream.readAllBytes());
                        html = renderTemplate(html, mv.getContext());
                        resp.setContentType("text/html;charset=utf-8");
                        resp.getWriter().write(html);
                    }
                }
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private String renderTemplate(String html, Map<String, String> context) {
        Matcher matcher = PATTERN.matcher(html);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = context.getOrDefault(key, "");
            matcher.appendReplacement(sb, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private Object[] resolveArgs(HttpServletRequest req, Method method) {
        Parameter[] parameters = method.getParameters();
        Object[] args = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            // 不添加注解得到的名字是被编译转换后的arg0，arg1，...
            Param parameterAnnotation = parameter.getAnnotation(Param.class);
            String value = null;
            if (parameterAnnotation != null) {
                value = req.getParameter(parameterAnnotation.value());
            } else {
                value = req.getParameter(parameter.getName());
            }
            Class<?> type = parameter.getType();
            if (String.class.isAssignableFrom(type)) {
                args[i] = value;
            } else if (Integer.class.isAssignableFrom(type)) {
                args[i] = Integer.parseInt(value);
            } else {
                args[i] = null;
            }
        }
        return args;
    }

    private WebHandler findHandler(HttpServletRequest req) {
        // localhost:port/a/b
        return handlerMap.get(req.getRequestURI());
    }

    @Override
    public Object afterInitializeBean(Object bean, String beanName) {
        if (!bean.getClass().isAnnotationPresent(Controller.class)) {
            return bean;
        }
        RequestMapping classRm = bean.getClass().getAnnotation(RequestMapping.class);
        String rootPath = classRm != null ? classRm.value() : "";
        Arrays.stream(bean.getClass().getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(RequestMapping.class))
                .forEach((method) -> {
                    RequestMapping methodRm = method.getAnnotation(RequestMapping.class);
                    if (methodRm != null) {
                        String key = rootPath.concat(methodRm.value());
                        if (handlerMap.put(key, new WebHandler(bean, method)) != null) {
                            throw new RuntimeException("controller 定义重复");
                        }
                    }
                });
        return bean;
    }
}
