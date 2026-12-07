package com.restful.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.multipart.MultipartResolver;

/**
 * Kiểm thử tích hợp toàn bộ cấu hình XML thực tế được khai báo trong web.xml:
 *   - /WEB-INF/spring/root-context.xml (import xml-data-access-objects.xml & xml-services.xml)
 *   - /WEB-INF/spring/appServlet/servlet-context.xml (ViewResolver, mvc:resources, i18n, MultipartResolver)
 */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration("src/main/webapp")
@ContextConfiguration(locations = {
        "file:src/main/webapp/WEB-INF/spring/root-context.xml",
        "file:src/main/webapp/WEB-INF/spring/appServlet/servlet-context.xml"
})
class SpringMvcWebAppTests {

    @Autowired
    private WebApplicationContext webAppContext;

    @Autowired
    private MessageSource messageSource;

    @Autowired
    private MultipartResolver multipartResolver;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(this.webAppContext).build();
    }

    @Test
    @DisplayName("1. Kiểm tra web.xml, root-context.xml và servlet-context.xml đúng chuẩn XML Config")
    void verifyWebXmlAndSpringXmlConfigurations() throws Exception {
        Path root = Paths.get("").toAbsolutePath();

        String webXml = Files.readString(root.resolve("src/main/webapp/WEB-INF/web.xml"), StandardCharsets.UTF_8);
        assertTrue(webXml.contains("/WEB-INF/spring/root-context.xml"),
                "web.xml must point contextConfigLocation to /WEB-INF/spring/root-context.xml");
        assertTrue(webXml.contains("org.springframework.web.context.ContextLoaderListener"),
                "web.xml must register ContextLoaderListener");
        assertTrue(webXml.contains("org.springframework.web.servlet.DispatcherServlet"),
                "web.xml must register DispatcherServlet");
        assertTrue(webXml.contains("/WEB-INF/spring/appServlet/servlet-context.xml"),
                "DispatcherServlet must point to /WEB-INF/spring/appServlet/servlet-context.xml");
        assertTrue(webXml.contains("<load-on-startup>1</load-on-startup>"),
                "DispatcherServlet must declare <load-on-startup>1</load-on-startup>");
        assertTrue(webXml.contains("<url-pattern>/</url-pattern>"),
                "DispatcherServlet must map to /");

        String rootXml = Files.readString(
                root.resolve("src/main/webapp/WEB-INF/spring/root-context.xml"), StandardCharsets.UTF_8);
        assertTrue(rootXml.contains("xml-data-access-objects.xml") && rootXml.contains("xml-services.xml"),
                "root-context.xml must import modular DAO and Service XML files");

        String servletXml = Files.readString(
                root.resolve("src/main/webapp/WEB-INF/spring/appServlet/servlet-context.xml"), StandardCharsets.UTF_8);
        assertTrue(servletXml.contains("spring-beans.xsd")
                && servletXml.contains("spring-mvc.xsd")
                && servletXml.contains("spring-context.xsd"),
                "servlet-context.xml must declare versionless spring-beans, spring-mvc, and spring-context schemas");
        assertTrue(servletXml.contains("<mvc:annotation-driven"),
                "servlet-context.xml must enable <mvc:annotation-driven/>");
        assertTrue(servletXml.contains("<mvc:resources"),
                "servlet-context.xml must map static resources with <mvc:resources/>");

        assertNotNull(multipartResolver, "StandardServletMultipartResolver must be registered");
    }

    @Test
    @DisplayName("2. Kiểm tra InternalResourceViewResolver phân giải các trang JSP trong /WEB-INF/views/")
    void verifyViewResolverAndProtectedJspViews() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(forwardedUrl("/WEB-INF/views/home.jsp"))
                .andExpect(model().attributeExists("categories", "products"));

        mockMvc.perform(get("/ajax"))
                .andExpect(status().isOk())
                .andExpect(view().name("ajax"))
                .andExpect(forwardedUrl("/WEB-INF/views/ajax.jsp"));
    }

    @Test
    @DisplayName("3. Kiểm tra luồng tài nguyên tĩnh <mvc:resources/> (index.html, css, js, images)")
    void verifyStaticResourcesMappingDoesNotBlockControllers() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/css/mystyles.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/resources/css/style.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/js/ajax-manager.js"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/images/placeholder.svg"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("4. Kiểm tra đa ngôn ngữ (i18n MessageSource & LocaleChangeInterceptor)")
    void verifyInternationalizationMessagesAndLocaleSwitch() throws Exception {
        String viTitle = messageSource.getMessage("app.title", null, new Locale("vi"));
        String enTitle = messageSource.getMessage("app.title", null, Locale.ENGLISH);

        assertEquals("Hệ Thống Spring MVC XML & RESTful API", viTitle);
        assertEquals("Spring MVC XML & RESTful API Platform", enTitle);

        mockMvc.perform(get("/").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(cookie().value("APP_LOCALE", "en"));
    }
}
