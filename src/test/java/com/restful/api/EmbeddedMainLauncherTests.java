package com.restful.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.apache.catalina.startup.Tomcat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Kiểm chứng hàm khởi chạy trực tiếp ApiApplication (Embedded Tomcat 9) hoạt động chuẩn xác
 * cho cả Thymeleaf, JSP và GraphQL.
 */
class EmbeddedMainLauncherTests {

    @Test
    @DisplayName("ApiApplication.startServer khởi chạy Embedded Tomcat 9 phục vụ Thymeleaf, JSP và GraphQL")
    void verifyEmbeddedTomcatMainLauncher() throws Exception {
        Tomcat tomcat = ApiApplication.startServer(0);
        try {
            int port = tomcat.getConnector().getLocalPort();
            assertTrue(port > 0, "Embedded Tomcat must bind a valid local port");

            String baseUrl = "http://localhost:" + port;
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            // 1. Kiểm tra trang Thymeleaf Home
            HttpResponse<String> thHome = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/thymeleaf/home")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, thHome.statusCode());
            assertTrue(thHome.body().contains("graphql-home-app"));

            // 2. Kiểm tra trang JSP Home
            HttpResponse<String> jspHome = client.send(
                    HttpRequest.newBuilder().uri(URI.create(baseUrl + "/home")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, jspHome.statusCode());
            assertTrue(jspHome.body().contains("Hệ Thống Spring MVC XML"));

            // 3. Kiểm tra endpoint GraphQL POST /graphql
            HttpResponse<String> gqlRes = client.send(
                    HttpRequest.newBuilder()
                            .uri(URI.create(baseUrl + "/graphql"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "{\"query\":\"query { productsSortedByPriceAsc { id name price } }\"}",
                                    StandardCharsets.UTF_8))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, gqlRes.statusCode());
            assertTrue(gqlRes.body().contains("\"productsSortedByPriceAsc\""));
        } finally {
            tomcat.stop();
            tomcat.destroy();
        }
    }
}
