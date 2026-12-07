package com.restful.api.controller;

import com.restful.api.dto.ApiResponse;
import com.restful.api.entity.Category;
import com.restful.api.service.CategoryService;
import com.restful.api.service.StorageService;
import java.util.List;
import java.util.Optional;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * RESTful API Controller quản lý Category (trả về JSON thông qua Jackson).
 */
@RestController
@RequestMapping("/api/v1/categories")
public class CategoryApiController {

    private final CategoryService categoryService;
    private final StorageService storageService;

    @Autowired
    public CategoryApiController(CategoryService categoryService, StorageService storageService) {
        this.categoryService = categoryService;
        this.storageService = storageService;
    }

    @GetMapping
    public ResponseEntity<List<Category>> getAll() {
        return ResponseEntity.ok(categoryService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Category> getById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(categoryService.findById(id));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Category>> searchByName(@RequestParam("name") String name) {
        Optional<Category> found = categoryService.findByName(name);
        if (found.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Không tìm thấy Category với tên: " + name));
        }
        return ResponseEntity.ok(ApiResponse.success("Tìm thấy Category", found.get()));
    }

    @PostMapping
    public ResponseEntity<Category> create(@Valid @RequestBody Category category) {
        Category saved = categoryService.save(category);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<Category>> createWithMultipart(
            @RequestParam("name") String name,
            @RequestParam(value = "iconFile", required = false) MultipartFile iconFile) {
        if (name == null || name.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ApiResponse.error("Tên danh mục không được để trống"));
        }
        String iconPath = (iconFile != null && !iconFile.isEmpty())
                ? storageService.store(iconFile, "category")
                : "category/default.png";
        Category saved = categoryService.save(new Category(name.trim(), iconPath));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Thêm Category kèm icon thành công", saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Category> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody Category category) {
        Category updated = categoryService.update(id, category);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        categoryService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
