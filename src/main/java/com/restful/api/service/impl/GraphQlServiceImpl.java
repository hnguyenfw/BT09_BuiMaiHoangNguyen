package com.restful.api.service.impl;

import com.restful.api.dto.GraphQlRequest;
import com.restful.api.dto.PageResult;
import com.restful.api.dto.ProductForm;
import com.restful.api.entity.Category;
import com.restful.api.entity.Product;
import com.restful.api.service.CategoryService;
import com.restful.api.service.GraphQlService;
import com.restful.api.service.ProductService;
import com.restful.api.util.ResourceNotFoundException;
import graphql.ExecutionInput;
import graphql.ExecutionResult;
import graphql.GraphQL;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.execution.DataFetcherExceptionHandler;
import graphql.execution.DataFetcherExceptionHandlerParameters;
import graphql.execution.DataFetcherExceptionHandlerResult;
import graphql.schema.DataFetchingEnvironment;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import graphql.schema.idl.TypeRuntimeWiring;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

/**
 * Triển khai GraphQL Engine dựa trên graphql-java 19.11, nạp schema từ classpath:graphql/schema.graphqls.
 */
@Service
public class GraphQlServiceImpl implements GraphQlService, InitializingBean {

    private final CategoryService categoryService;
    private final ProductService productService;
    private GraphQL graphQL;

    @Autowired
    public GraphQlServiceImpl(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        ClassPathResource schemaResource = new ClassPathResource("graphql/schema.graphqls");
        String sdl;
        try (InputStream inputStream = schemaResource.getInputStream()) {
            sdl = StreamUtils.copyToString(inputStream, StandardCharsets.UTF_8);
        }

        TypeDefinitionRegistry typeRegistry = new SchemaParser().parse(sdl);
        RuntimeWiring runtimeWiring = buildRuntimeWiring();
        GraphQLSchema graphQLSchema = new SchemaGenerator().makeExecutableSchema(typeRegistry, runtimeWiring);

        this.graphQL = GraphQL.newGraphQL(graphQLSchema)
                .defaultDataFetcherExceptionHandler(createExceptionHandler())
                .build();
    }

    @Override
    public Map<String, Object> execute(GraphQlRequest request) {
        if (request == null || request.getQuery() == null || request.getQuery().isBlank()) {
            Map<String, Object> errorSpec = new LinkedHashMap<>();
            errorSpec.put("errors", Collections.singletonList(
                    Collections.singletonMap("message", "Truy vấn GraphQL (query) không được để trống")
            ));
            return errorSpec;
        }

        Map<String, Object> variables = (request.getVariables() != null)
                ? request.getVariables()
                : Collections.emptyMap();

        ExecutionInput.Builder executionInputBuilder = ExecutionInput.newExecutionInput()
                .query(request.getQuery())
                .variables(variables);

        if (request.getOperationName() != null && !request.getOperationName().isBlank()) {
            executionInputBuilder.operationName(request.getOperationName().trim());
        }

        ExecutionResult executionResult = graphQL.execute(executionInputBuilder.build());
        return executionResult.toSpecification();
    }

    private RuntimeWiring buildRuntimeWiring() {
        return RuntimeWiring.newRuntimeWiring()
                .type(TypeRuntimeWiring.newTypeWiring("Query")
                        .dataFetcher("productsSortedByPriceAsc", env -> productService.findAllOrderByPriceAsc())
                        .dataFetcher("productsByCategory", this::fetchProductsByCategory)
                        .dataFetcher("productsPage", this::fetchProductsPage)
                        .dataFetcher("categoriesPage", this::fetchCategoriesPage)
                        .dataFetcher("categories", env -> categoryService.findAll())
                        .dataFetcher("categoryById", this::fetchCategoryById)
                        .dataFetcher("products", env -> productService.findAll())
                        .dataFetcher("productById", this::fetchProductById))
                .type(TypeRuntimeWiring.newTypeWiring("Mutation")
                        .dataFetcher("createCategory", this::mutateCreateCategory)
                        .dataFetcher("updateCategory", this::mutateUpdateCategory)
                        .dataFetcher("deleteCategory", this::mutateDeleteCategory)
                        .dataFetcher("createProduct", this::mutateCreateProduct)
                        .dataFetcher("updateProduct", this::mutateUpdateProduct)
                        .dataFetcher("deleteProduct", this::mutateDeleteProduct))
                .type(buildPageTypeWiring("CategoryPage"))
                .type(buildPageTypeWiring("ProductPage"))
                .build();
    }

    private TypeRuntimeWiring.Builder buildPageTypeWiring(String typeName) {
        return TypeRuntimeWiring.newTypeWiring(typeName)
                .dataFetcher("items", env -> ((PageResult<?>) env.getSource()).getItems())
                .dataFetcher("page", env -> ((PageResult<?>) env.getSource()).getPage())
                .dataFetcher("size", env -> ((PageResult<?>) env.getSource()).getSize())
                .dataFetcher("totalElements", env -> {
                    long total = ((PageResult<?>) env.getSource()).getTotalElements();
                    return (int) Math.min(total, Integer.MAX_VALUE);
                })
                .dataFetcher("totalPages", env -> ((PageResult<?>) env.getSource()).getTotalPages())
                .dataFetcher("hasNext", env -> ((PageResult<?>) env.getSource()).isHasNext())
                .dataFetcher("hasPrevious", env -> ((PageResult<?>) env.getSource()).isHasPrevious());
    }

    private List<Product> fetchProductsByCategory(DataFetchingEnvironment env) {
        Long categoryId = parseRequiredId(env.getArgument("categoryId"), "categoryId");
        return productService.findByCategoryId(categoryId);
    }

    private PageResult<Product> fetchProductsPage(DataFetchingEnvironment env) {
        String keyword = asTrimmedOrNull(env.getArgument("keyword"));
        Long categoryId = parseOptionalId(env.getArgument("categoryId"), "categoryId");
        int page = parseIntOrDefault(env.getArgument("page"), 0);
        int size = parseIntOrDefault(env.getArgument("size"), 5);
        String sortDir = asTrimmedOrNull(env.getArgument("sortDir"));
        if (sortDir == null) {
            sortDir = "asc";
        }
        return productService.searchPaginated(keyword, categoryId, page, size, sortDir);
    }

    private PageResult<Category> fetchCategoriesPage(DataFetchingEnvironment env) {
        String keyword = asTrimmedOrNull(env.getArgument("keyword"));
        int page = parseIntOrDefault(env.getArgument("page"), 0);
        int size = parseIntOrDefault(env.getArgument("size"), 5);
        return categoryService.searchPaginated(keyword, page, size);
    }

    private Category fetchCategoryById(DataFetchingEnvironment env) {
        Long id = parseRequiredId(env.getArgument("id"), "id");
        return categoryService.findById(id);
    }

    private Product fetchProductById(DataFetchingEnvironment env) {
        Long id = parseRequiredId(env.getArgument("id"), "id");
        return productService.findById(id);
    }

    private Category mutateCreateCategory(DataFetchingEnvironment env) {
        Category category = parseCategoryInput(env.getArgument("input"));
        return categoryService.save(category);
    }

    private Category mutateUpdateCategory(DataFetchingEnvironment env) {
        Long id = parseRequiredId(env.getArgument("id"), "id");
        Category categoryData = parseCategoryInput(env.getArgument("input"));
        return categoryService.update(id, categoryData);
    }

    private Boolean mutateDeleteCategory(DataFetchingEnvironment env) {
        Long id = parseRequiredId(env.getArgument("id"), "id");
        categoryService.deleteById(id);
        return Boolean.TRUE;
    }

    private Product mutateCreateProduct(DataFetchingEnvironment env) {
        ProductForm form = parseProductInput(env.getArgument("input"));
        form.setId(null);
        return productService.saveFromForm(form);
    }

    private Product mutateUpdateProduct(DataFetchingEnvironment env) {
        Long id = parseRequiredId(env.getArgument("id"), "id");
        ProductForm form = parseProductInput(env.getArgument("input"));
        return productService.updateFromForm(id, form);
    }

    private Boolean mutateDeleteProduct(DataFetchingEnvironment env) {
        Long id = parseRequiredId(env.getArgument("id"), "id");
        productService.deleteById(id);
        return Boolean.TRUE;
    }

    private Category parseCategoryInput(Object rawInput) {
        Map<String, Object> input = extractInputMap(rawInput, "CategoryInput");
        String name = asTrimmedOrNull(input.get("name"));
        if (name == null) {
            throw new IllegalArgumentException("Tên danh mục không được để trống");
        }
        String icon = asTrimmedOrNull(input.get("icon"));
        return new Category(name, icon);
    }

    private ProductForm parseProductInput(Object rawInput) {
        Map<String, Object> input = extractInputMap(rawInput, "ProductInput");
        String name = asTrimmedOrNull(input.get("name"));
        if (name == null) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống");
        }
        Double price = parseRequiredPrice(input.get("price"));
        String description = asTrimmedOrNull(input.get("description"));
        String image = asTrimmedOrNull(input.get("image"));
        Long categoryId = parseOptionalId(input.get("categoryId"), "categoryId");

        ProductForm form = new ProductForm(name, price, description, categoryId);
        form.setImage(image);
        return form;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractInputMap(Object rawInput, String inputTypeName) {
        if (!(rawInput instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("Dữ liệu đầu vào " + inputTypeName + " không hợp lệ");
        }
        return (Map<String, Object>) rawInput;
    }

    private Long parseRequiredId(Object raw, String fieldName) {
        Long parsed = parseOptionalId(raw, fieldName);
        if (parsed == null) {
            throw new IllegalArgumentException("Tham số " + fieldName + " không được để trống");
        }
        return parsed;
    }

    private Long parseOptionalId(Object raw, String fieldName) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number) {
            return ((Number) raw).longValue();
        }
        String text = raw.toString().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Tham số " + fieldName + " không hợp lệ: " + text);
        }
    }

    private int parseIntOrDefault(Object raw, int defaultValue) {
        if (raw == null) {
            return defaultValue;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        String text = raw.toString().trim();
        if (text.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Giá trị số nguyên không hợp lệ: " + text);
        }
    }

    private Double parseRequiredPrice(Object raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Giá sản phẩm là bắt buộc");
        }
        double value;
        if (raw instanceof Number) {
            value = ((Number) raw).doubleValue();
        } else {
            String text = raw.toString().trim();
            if (text.isEmpty()) {
                throw new IllegalArgumentException("Giá sản phẩm là bắt buộc");
            }
            try {
                value = Double.parseDouble(text);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Giá sản phẩm không hợp lệ: " + text);
            }
        }
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0) {
            throw new IllegalArgumentException("Giá sản phẩm phải lớn hơn hoặc bằng 0");
        }
        return value;
    }

    private String asTrimmedOrNull(Object raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.toString().trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private DataFetcherExceptionHandler createExceptionHandler() {
        return new DataFetcherExceptionHandler() {

            private DataFetcherExceptionHandlerResult buildResult(DataFetcherExceptionHandlerParameters params) {
                Throwable ex = unwrapException(params.getException());
                String message;
                if (ex instanceof ResourceNotFoundException || ex instanceof IllegalArgumentException) {
                    message = ex.getMessage();
                } else if (ex != null && ex.getMessage() != null && !ex.getMessage().isBlank()) {
                    message = ex.getMessage();
                } else {
                    message = "Đã xảy ra lỗi khi xử lý truy vấn GraphQL";
                }

                GraphQLError error;
                if (params.getDataFetchingEnvironment() != null) {
                    error = GraphqlErrorBuilder.newError(params.getDataFetchingEnvironment())
                            .message(message)
                            .build();
                } else {
                    error = GraphqlErrorBuilder.newError()
                            .message(message)
                            .path(params.getPath())
                            .location(params.getSourceLocation())
                            .build();
                }

                return DataFetcherExceptionHandlerResult.newResult()
                        .error(error)
                        .build();
            }

            @Override
            public CompletableFuture<DataFetcherExceptionHandlerResult> handleException(
                    DataFetcherExceptionHandlerParameters handlerParameters) {
                return CompletableFuture.completedFuture(buildResult(handlerParameters));
            }

            @SuppressWarnings("deprecation")
            public DataFetcherExceptionHandlerResult onException(
                    DataFetcherExceptionHandlerParameters handlerParameters) {
                return buildResult(handlerParameters);
            }
        };
    }

    private Throwable unwrapException(Throwable throwable) {
        Throwable current = throwable;
        while ((current instanceof CompletionException || current instanceof InvocationTargetException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
