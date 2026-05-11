package com.springMVC;

import com.miniSpring.Autowired;
import com.miniSpring.Component;
import com.miniSpring.PostConstruct;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import org.slf4j.bridge.SLF4JBridgeHandler;

import java.io.File;
import java.util.logging.LogManager;

@Component
public class TomcatServer {

    @Autowired
    private DispatcherServlet dispatcherServlet;

    public static void main(String[] args) throws LifecycleException {
        TomcatServer tomcatServer = new TomcatServer();
        tomcatServer.start();
    }

    @PostConstruct
    public void start() throws LifecycleException {
        // 设置日志样式
        LogManager.getLogManager().reset();
        SLF4JBridgeHandler.removeHandlersForRootLogger();
        SLF4JBridgeHandler.install();

        int port = 8098;
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(port);
        tomcat.getConnector();

        String contextPath = "";
        String docBasePath = new File(".").getAbsolutePath();
        Context ctx = tomcat.addContext(contextPath, docBasePath);

        // 分发请求
        tomcat.addServlet(contextPath, "dispatcherServlet", dispatcherServlet);

        ctx.addServletMappingDecoded("/*", "dispatcherServlet");
        tomcat.start();
        System.out.println("tomcat started: http://localhost:" + port + "/");
    }
}
