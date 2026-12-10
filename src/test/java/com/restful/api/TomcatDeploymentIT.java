package com.restful.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Kiểm thử tích hợp thực tế (Failsafe Integration Test) sau khi triển khai gói api.war lên Apache Tomcat 9:
 *   1. Kiểm tra log console Tomcat nạp ContextLoaderListener & DispatcherServlet không phát sinh Exception.
 *   2. Truy cập thực tế qua HTTP tới toàn bộ URL tĩnh, trang JSP, i18n, bảo vệ /WEB-INF/ và RESTful JSON API.
 */
class TomcatDeploymentIT {

    private static final String BASE_URL = System.getProperty("tomcat.base.url", "http://localhost:18089/api");

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Test
    @DisplayName("1. Kiểm tra log console Apache Tomcat 9 không phát sinh Exception khi nạp Context")
    void verifyTomcatConsoleLogHasNoContextExceptions() throws Exception {
        Path tomcatLog = Paths.get("target/cargo/tomcat-output.log");
        assertTrue(Files.isRegularFile(tomcatLog), "Tomcat output log should exist at target/cargo/tomcat-output.log");

        String logContent = Files.readString(tomcatLog, StandardCharsets.UTF_8);
        assertTrue(logContent.contains("Root WebApplicationContext") || logContent.contains("ContextLoader"),
                "Tomcat log must record Root WebApplicationContext initialization");
        assertFalse(logContent.contains("Context initialization failed"),
                "Root / Web Context initialization must not fail");
        assertFalse(logContent.contains("SEVERE:"),
                "Tomcat startup console must not contain SEVERE errors");
    }

    @Test
    @DisplayName("2. Truy cập thực tế các URL tĩnh, JSP Views, bảo vệ /WEB-INF/ và RESTful API trên Tomcat 9")
    void verifyLiveEndpointsOnDeployedTomcat9() throws Exception {
        // 1. Tài nguyên tĩnh qua <mvc:resources/>
        HttpResponse<String> staticHtml = sendGet("/index.html");
        assertEquals(200, staticHtml.statusCode());
        assertTrue(staticHtml.body().contains("Spring MVC Web Application (WAR)"));

        HttpResponse<String> staticCss = sendGet("/css/mystyles.css");
        assertEquals(200, staticCss.statusCode());

        // 2. Trang chủ JSP (/home) + chuyển đổi ngôn ngữ (?lang=en)
        HttpResponse<String> homeVi = sendGet("/home");
        assertEquals(200, homeVi.statusCode());
        assertTrue(homeVi.body().contains("Hệ Thống Spring MVC XML"));

        HttpResponse<String> homeEn = sendGet("/home?lang=en");
        assertEquals(200, homeEn.statusCode());
        assertTrue(homeEn.body().contains("Spring MVC XML &amp; RESTful API Platform")
                || homeEn.body().contains("Spring MVC XML & RESTful API Platform"));

        // 3. Các trang MVC @Controller (/products, /products/1, /products/new, /ajax)
        assertEquals(200, sendGet("/products").statusCode());
        assertEquals(200, sendGet("/products/1").statusCode());
        assertEquals(200, sendGet("/products/new").statusCode());
        assertEquals(200, sendGet("/ajax").statusCode());

        // 4. Đảm bảo file JSP trong /WEB-INF/views/ bị chặn truy cập trực tiếp (404)
        HttpResponse<String> directJsp = sendGet("/WEB-INF/views/home.jsp");
        assertEquals(404, directJsp.statusCode());

        // 5. Các endpoint RESTful API JSON (/api/v1/categories & /api/v1/products)
        HttpResponse<String> categoriesJson = sendGet("/api/v1/categories");
        assertEquals(200, categoriesJson.statusCode());
        assertTrue(categoriesJson.body().contains("Quần Áo Nam"));

        HttpRequest postCategory = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/v1/categories"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"name\":\"Đồng Hồ Thông Minh\",\"icon\":\"category/watch.png\"}",
                        StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> createdRes = httpClient.send(postCategory, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, createdRes.statusCode());
        assertTrue(createdRes.body().contains("Đồng Hồ Thông Minh"));

        HttpResponse<String> productsJson = sendGet("/api/v1/products");
        assertEquals(200, productsJson.statusCode());
        assertTrue(productsJson.body().contains("Áo Sơ Mi Oxford Nam"));

        // 6. Kiểm chứng các trang Thymeleaf 3.1 (/thymeleaf/home & /thymeleaf/manage) và GraphQL (/graphql) trên Tomcat 9
        HttpResponse<String> thymeleafHome = sendGet("/thymeleaf/home");
        assertEquals(200, thymeleafHome.statusCode());
        assertTrue(thymeleafHome.body().contains("graphql-home-app"));
        assertTrue(thymeleafHome.body().contains("/api/graphql"));

        HttpResponse<String> thymeleafManage = sendGet("/thymeleaf/manage");
        assertEquals(200, thymeleafManage.statusCode());
        assertTrue(thymeleafManage.body().contains("graphql-manage-app"));

        HttpRequest gqlPriceAsc = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/graphql"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"query\":\"query { productsSortedByPriceAsc { id name price } categoriesPage(page:0,size:3) { totalElements totalPages items { id name } } }\"}",
                        StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> gqlRes = httpClient.send(gqlPriceAsc, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, gqlRes.statusCode());
        assertTrue(gqlRes.body().contains("\"productsSortedByPriceAsc\""));
        assertTrue(gqlRes.body().contains("\"categoriesPage\""));
    }

    private HttpResponse<String> sendGet(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Accept", "text/html,application/json,*/*")
                .GET()
                .build();
        return httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }
}
