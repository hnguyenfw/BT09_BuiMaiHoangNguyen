package com.restful.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.fasterxml.jackson.databind.JsonNode;
import com.restful.api.dto.GraphQlRequest;
import com.restful.api.util.JsonUtil;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Kiểm thử tích hợp GraphQL API (/graphql) và giao diện Thymeleaf 3.1 (/thymeleaf/home, /thymeleaf/manage).
 */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration("src/main/webapp")
@ContextConfiguration(locations = {
        "file:src/main/webapp/WEB-INF/spring/root-context.xml",
        "file:src/main/webapp/WEB-INF/spring/appServlet/servlet-context.xml"
})
class GraphQlAndThymeleafTests {

    @Autowired
    private WebApplicationContext webAppContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(this.webAppContext).build();
    }

    @Test
    @DisplayName("1. ThymeleafViewResolver kết xuất trang /thymeleaf/home và /thymeleaf/manage kèm i18n")
    void verifyThymeleafViewsRenderCleanly() throws Exception {
        mockMvc.perform(get("/thymeleaf/home"))
                .andExpect(status().isOk())
                .andExpect(view().name("thymeleaf/home"))
                .andExpect(model().attributeExists("categories", "initialProductsCount"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Cổng Thương Mại GraphQL")))
                .andExpect(content().string(containsString("data-graphql-url=\"/graphql\"")));

        mockMvc.perform(get("/thymeleaf/home").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("GraphQL &amp; Thymeleaf AJAX Commerce Portal")));

        mockMvc.perform(get("/thymeleaf/manage"))
                .andExpect(status().isOk())
                .andExpect(view().name("thymeleaf/manage"))
                .andExpect(content().string(containsString("graphql-manage-app")));
    }

    @Test
    @DisplayName("2. GraphQL Query: productsSortedByPriceAsc trả về toàn bộ Product theo giá tăng dần")
    void verifyProductsSortedByPriceAscQuery() throws Exception {
        GraphQlRequest req = new GraphQlRequest();
        req.setQuery("query { productsSortedByPriceAsc { id name price category { id name } } }");

        MvcResult result = mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productsSortedByPriceAsc", hasSize(greaterThanOrEqualTo(9))))
                .andReturn();

        JsonNode root = JsonUtil.getObjectMapper().readTree(
                result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        JsonNode items = root.path("data").path("productsSortedByPriceAsc");

        double previousPrice = -1.0;
        for (JsonNode item : items) {
            double currentPrice = item.path("price").asDouble();
            assertTrue(currentPrice >= previousPrice,
                    "Products must be sorted by price low-to-high, but " + currentPrice + " < " + previousPrice);
            previousPrice = currentPrice;
        }
    }

    @Test
    @DisplayName("3. GraphQL Query: productsByCategory trả về đúng danh sách Product của 01 Category")
    void verifyProductsBySingleCategoryQuery() throws Exception {
        // Lấy ID của Category đầu tiên
        GraphQlRequest catQuery = new GraphQlRequest();
        catQuery.setQuery("query { categories { id name } }");
        MvcResult catRes = mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(catQuery)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode catRoot = JsonUtil.getObjectMapper().readTree(
                catRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        String targetCategoryId = catRoot.path("data").path("categories").get(0).path("id").asText();

        GraphQlRequest prodByCatReq = new GraphQlRequest();
        prodByCatReq.setQuery("query($cid: ID!) { productsByCategory(categoryId: $cid) { id name price category { id name } } }");
        prodByCatReq.setVariables(Map.of("cid", targetCategoryId));

        MvcResult result = mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(prodByCatReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productsByCategory", hasSize(greaterThanOrEqualTo(1))))
                .andReturn();

        JsonNode items = JsonUtil.getObjectMapper()
                .readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("productsByCategory");
        for (JsonNode item : items) {
            assertTrue(targetCategoryId.equals(item.path("category").path("id").asText()),
                    "Every product returned by productsByCategory must belong to category " + targetCategoryId);
        }
    }

    @Test
    @DisplayName("4. GraphQL CRUD, Tìm kiếm & Phân trang trên cả hai bảng Category và Product")
    void verifyGraphQlCrudSearchAndPagination() throws Exception {
        // 4.1 Tạo mới Category qua GraphQL Mutation
        GraphQlRequest createCat = new GraphQlRequest();
        createCat.setQuery("mutation($in: CategoryInput!) { createCategory(input: $in) { id name icon } }");
        createCat.setVariables(Map.of("in", Map.of("name", "Thiết Bị Âm Thanh GraphQL", "icon", "category/audio.png")));

        MvcResult createCatRes = mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(createCat)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createCategory.name", is("Thiết Bị Âm Thanh GraphQL")))
                .andReturn();

        String newCatId = JsonUtil.getObjectMapper()
                .readTree(createCatRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("createCategory").path("id").asText();

        // 4.2 Tìm kiếm có phân trang trên bảng Category
        GraphQlRequest searchCatPage = new GraphQlRequest();
        searchCatPage.setQuery("query($kw: String, $p: Int, $s: Int) { categoriesPage(keyword: $kw, page: $p, size: $s) { totalElements totalPages items { id name } } }");
        searchCatPage.setVariables(Map.of("kw", "Âm Thanh GraphQL", "p", 0, "s", 3));

        mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(searchCatPage)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoriesPage.totalElements", is(1)))
                .andExpect(jsonPath("$.data.categoriesPage.items[0].id", is(newCatId)));

        // 4.3 Tạo mới Product thuộc Category vừa tạo qua GraphQL Mutation
        Map<String, Object> prodInput = new LinkedHashMap<>();
        prodInput.put("name", "Tai Nghe Chống Ồn Studio");
        prodInput.put("price", 159.5);
        prodInput.put("description", "Âm thanh Hi-Res không dây");
        prodInput.put("categoryId", newCatId);

        GraphQlRequest createProd = new GraphQlRequest();
        createProd.setQuery("mutation($in: ProductInput!) { createProduct(input: $in) { id name price category { id name } } }");
        createProd.setVariables(Map.of("in", prodInput));

        MvcResult createProdRes = mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(createProd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createProduct.name", is("Tai Nghe Chống Ồn Studio")))
                .andExpect(jsonPath("$.data.createProduct.category.id", is(newCatId)))
                .andReturn();

        String newProdId = JsonUtil.getObjectMapper()
                .readTree(createProdRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("createProduct").path("id").asText();

        // 4.4 Tìm kiếm & phân trang trên bảng Product
        GraphQlRequest searchProdPage = new GraphQlRequest();
        searchProdPage.setQuery("query($kw: String, $cid: ID, $p: Int, $s: Int) { productsPage(keyword: $kw, categoryId: $cid, page: $p, size: $s) { totalElements totalPages page size items { id name price } } }");
        searchProdPage.setVariables(Map.of("kw", "Chống Ồn Studio", "cid", newCatId, "p", 0, "s", 5));

        mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(searchProdPage)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.productsPage.totalElements", is(1)))
                .andExpect(jsonPath("$.data.productsPage.items[0].id", is(newProdId)));

        // 4.5 Cập nhật Product & Category qua GraphQL Mutation
        Map<String, Object> updateProdInput = new LinkedHashMap<>(prodInput);
        updateProdInput.put("name", "Tai Nghe Chống Ồn Studio Pro");
        updateProdInput.put("price", 179.0);

        GraphQlRequest updateProd = new GraphQlRequest();
        updateProd.setQuery("mutation($id: ID!, $in: ProductInput!) { updateProduct(id: $id, input: $in) { id name price } }");
        updateProd.setVariables(Map.of("id", newProdId, "in", updateProdInput));

        mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(updateProd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updateProduct.name", is("Tai Nghe Chống Ồn Studio Pro")))
                .andExpect(jsonPath("$.data.updateProduct.price", is(179.0)));

        GraphQlRequest updateCat = new GraphQlRequest();
        updateCat.setQuery("mutation($id: ID!, $in: CategoryInput!) { updateCategory(id: $id, input: $in) { id name } }");
        updateCat.setVariables(Map.of("id", newCatId, "in", Map.of("name", "Âm Thanh Hi-Fi GraphQL", "icon", "category/hifi.png")));

        mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(updateCat)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updateCategory.name", is("Âm Thanh Hi-Fi GraphQL")));

        // 4.6 Xóa Product & Category qua GraphQL Mutation
        GraphQlRequest delProd = new GraphQlRequest();
        delProd.setQuery("mutation($id: ID!) { deleteProduct(id: $id) }");
        delProd.setVariables(Map.of("id", newProdId));

        mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(delProd)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleteProduct", is(true)));

        GraphQlRequest delCat = new GraphQlRequest();
        delCat.setQuery("mutation($id: ID!) { deleteCategory(id: $id) }");
        delCat.setVariables(Map.of("id", newCatId));

        mockMvc.perform(post("/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JsonUtil.toJson(delCat)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleteCategory", is(true)));
    }
}
