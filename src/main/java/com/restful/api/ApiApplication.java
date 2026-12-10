package com.restful.api;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.apache.tomcat.util.scan.StandardJarScanner;

/**
 * Điểm khởi chạy trực tiếp ứng dụng bằng hàm main() trong IDE (VS Code / IntelliJ / Eclipse)
 * hoặc qua Maven (.\mvnw.cmd compile exec:java).
 *
 * Khởi động Embedded Apache Tomcat 9 nạp trực tiếp cấu hình chuẩn Spring MVC WAR tại src/main/webapp
 * (WEB-INF/web.xml -> root-context.xml & servlet-context.xml, hỗ trợ đầy đủ Thymeleaf, JSP và GraphQL).
 */
public class ApiApplication {

    public static void main(String[] args) throws Exception {
        int port = resolvePort(args);
        Tomcat tomcat = startServer(port);
        int activePort = tomcat.getConnector().getLocalPort();

        System.out.println("======================================================================");
        System.out.println("  Spring MVC + Thymeleaf + GraphQL Application Started Successfully!");
        System.out.println("  -> Thymeleaf + GraphQL Home : http://localhost:" + activePort + "/thymeleaf/home");
        System.out.println("  -> GraphQL CRUD & Pagination: http://localhost:" + activePort + "/thymeleaf/manage");
        System.out.println("  -> GraphQL HTTP Endpoint    : http://localhost:" + activePort + "/graphql");
        System.out.println("  -> JSP Dashboard            : http://localhost:" + activePort + "/home");
        System.out.println("  -> Static Entry Page        : http://localhost:" + activePort + "/index.html");
        System.out.println("======================================================================");

        tomcat.getServer().await();
    }

    public static Tomcat startServer(int port) throws Exception {
        Path baseDir = Files.createTempDirectory("springmvc-embedded-tomcat-").toAbsolutePath();
        baseDir.toFile().deleteOnExit();

        Path webappDir = resolveWebappDirectory();
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(baseDir.toString());

        Connector connector = new Connector("org.apache.coyote.http11.Http11NioProtocol");
        connector.setPort(port);
        connector.setURIEncoding("UTF-8");
        tomcat.getService().addConnector(connector);
        tomcat.setConnector(connector);

        StandardContext context = (StandardContext) tomcat.addWebapp("", webappDir.toString());
        context.setParentClassLoader(ApiApplication.class.getClassLoader());

        WebResourceRoot resources = new StandardRoot(context);
        Path classesDir = webappDir.getParent().getParent().getParent().resolve("target/classes").normalize();
        if (Files.isDirectory(classesDir)) {
            resources.addPreResources(new DirResourceSet(
                    resources, "/WEB-INF/classes", classesDir.toString(), "/"));
        }
        context.setResources(resources);

        if (context.getJarScanner() instanceof StandardJarScanner jarScanner) {
            jarScanner.setScanClassPath(true);
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (tomcat.getServer() != null) {
                    tomcat.stop();
                    tomcat.destroy();
                }
            } catch (Exception ignored) {
            }
        }));

        tomcat.start();
        return tomcat;
    }

    private static Path resolveWebappDirectory() {
        Path direct = Paths.get("src/main/webapp").toAbsolutePath();
        if (Files.isDirectory(direct)) {
            return direct;
        }
        Path nested = Paths.get("api/src/main/webapp").toAbsolutePath();
        if (Files.isDirectory(nested)) {
            return nested;
        }
        throw new IllegalStateException("Không tìm thấy thư mục src/main/webapp từ thư mục hiện tại: "
                + Paths.get("").toAbsolutePath());
    }

    private static int resolvePort(String[] args) {
        if (args != null) {
            for (String arg : args) {
                if (arg != null && arg.startsWith("--server.port=")) {
                    return Integer.parseInt(arg.substring("--server.port=".length()).trim());
                }
            }
        }
        String sysPort = System.getProperty("server.port");
        if (sysPort != null && !sysPort.isBlank()) {
            return Integer.parseInt(sysPort.trim());
        }
        try (InputStream in = ApiApplication.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (in != null) {
                Properties props = new Properties();
                props.load(in);
                String configured = props.getProperty("server.port");
                if (configured != null && !configured.isBlank()) {
                    return Integer.parseInt(configured.trim());
                }
            }
        } catch (Exception ignored) {
        }
        return 8080;
    }
}
