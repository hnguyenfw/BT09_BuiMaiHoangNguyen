package com.restful.api;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.restful.api.dto.ProductForm;
import com.restful.api.entity.Category;
import com.restful.api.entity.Product;
import com.restful.api.util.JsonUtil;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

/**
 * Kiểm thử các endpoint Controller & REST API bằng file cấu hình rút gọn test-config.xml
 * (chỉ gồm component-scan và mvc:annotation-driven, lược bỏ viewResolver & mvc:resources).
 */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(locations = "classpath:test-config.xml")
class TestConfigMockMvcTests {

    @Autowired
    private WebApplicationContext webAppContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(this.webAppContext).build();
    }

    @Test
    @DisplayName("1. Xác nhận test-config.xml đã lược bỏ InternalResourceViewResolver và mvc:resources")
    void verifyTestConfigOmitsViewResolverAndResources() throws Exception {
        String[] viewResolverBeans = webAppContext.getBeanNamesForType(InternalResourceViewResolver.class);
        assertFalse(viewResolverBeans.length > 0,
                "test-config.xml must omit InternalResourceViewResolver");

        Path testConfigPath = Paths.get("src/test/resources/test-config.xml");
        String xml = Files.readString(testConfigPath, StandardCharsets.UTF_8);
        assertFalse(xml.contains("<mvc:resources"), "test-config.xml must omit <mvc:resources/>");
    }

    @Test
    @DisplayName("2. Kiểm tra MVC @Controller (@RequestParam, @PathVariable, @ModelAttribute)")
    void verifyMvcControllerEndpointsWithTestConfig() throws Exception {
        // GET /products?keyword=... (@RequestParam)
        mockMvc.perform(get("/products").param("keyword", "Oxford"))
                .andExpect(status().isOk())
                .andExpect(view().name("product-list"))
                .andExpect(model().attribute("keyword", "Oxford"))
                .andExpect(model().attributeExists("products"));

        // GET /products/new (khởi tạo form @ModelAttribute)
        mockMvc.perform(get("/products/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("product-form"))
                .andExpect(model().attributeExists("productForm", "categories"));

        // POST /products/save (@ModelAttribute + MultipartFile upload)
        MockMultipartFile sampleImg = new MockMultipartFile(
                "imageFile", "sneaker.png", "image/png", new byte[]{1, 2, 3, 4});

        mockMvc.perform(multipart("/products/save")
                        .file(sampleImg)
                        .param("name", "Giày Sneaker Canvas")
                        .param("price", "45.5")
                        .param("description", " Đế cao su êm ái"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/products/*"));
    }

    @Test
    @DisplayName("3. Kiểm tra RESTful API Category & Product (@RequestBody, @PathVariable, Multipart)")
    void verifyCategoryAndProductRestEndpoints() throws Exception {
        // Tạo Category qua POST JSON
        Category catReq = new Category("Thiết Bị Đeo Thông Minh", "category/wearable.png");
        MvcResult catRes = mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(catReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Thiết Bị Đeo Thông Minh")))
                .andReturn();

        Category createdCat = JsonUtil.fromJson(
                catRes.getResponse().getContentAsString(StandardCharsets.UTF_8),
                Category.class);
        assertNotNull(createdCat.getId());

        // Tạo Product gắn với Category qua POST /api/v1/products
        ProductForm prodReq = new ProductForm("Smartwatch Pro X", 129.0, "GPS & đo nhịp tim", createdCat.getId());
        MvcResult prodRes = mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(prodReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Smartwatch Pro X")))
                .andExpect(jsonPath("$.category.id", is(createdCat.getId().intValue())))
                .andReturn();

        Product createdProd = JsonUtil.fromJson(
                prodRes.getResponse().getContentAsString(StandardCharsets.UTF_8),
                Product.class);

        // Cập nhật Product qua PUT /api/v1/products/{id}
        ProductForm updateReq = new ProductForm("Smartwatch Pro X2", 149.0, "Bản nâng cấp AMOLED", createdCat.getId());
        mockMvc.perform(put("/api/v1/products/" + createdProd.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Smartwatch Pro X2")))
                .andExpect(jsonPath("$.price", is(149.0)));

        // GET danh sách Product
        mockMvc.perform(get("/api/v1/products").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        // Xóa Product và Category
        mockMvc.perform(delete("/api/v1/products/" + createdProd.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/categories/" + createdCat.getId()))
                .andExpect(status().isNoContent());
    }
}
