package com.restful.api.controller;

import com.restful.api.dto.ProductForm;
import com.restful.api.entity.Product;
import com.restful.api.service.CategoryService;
import com.restful.api.service.ProductService;
import com.restful.api.service.StorageService;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

/**
 * Web MVC Controller quản lý Sản phẩm trên giao diện JSP:
 * minh họa @RequestParam, @PathVariable, @ModelAttribute và MultipartFile upload.
 */
@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final StorageService storageService;

    @Autowired
    public ProductController(ProductService productService,
                             CategoryService categoryService,
                             StorageService storageService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.storageService = storageService;
    }

    @GetMapping
    public String listProducts(
            @RequestParam(value = "keyword", required = false) String keyword,
            Model model) {
        model.addAttribute("keyword", keyword);
        model.addAttribute("products", productService.search(keyword));
        return "product-list";
    }

    @GetMapping("/{id}")
    public String viewProductDetail(@PathVariable("id") Long id, Model model) {
        Product product = productService.findById(id);
        model.addAttribute("product", product);
        return "product-detail";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("productForm", new ProductForm());
        model.addAttribute("categories", categoryService.findAll());
        return "product-form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model) {
        Product existing = productService.findById(id);
        ProductForm form = new ProductForm();
        form.setId(existing.getId());
        form.setName(existing.getName());
        form.setPrice(existing.getPrice());
        form.setDescription(existing.getDescription());
        form.setImage(existing.getImage());
        if (existing.getCategory() != null) {
            form.setCategoryId(existing.getCategory().getId());
        }
        model.addAttribute("productForm", form);
        model.addAttribute("categories", categoryService.findAll());
        return "product-form";
    }

    @PostMapping("/save")
    public String saveProduct(
            @Valid @ModelAttribute("productForm") ProductForm productForm,
            BindingResult bindingResult,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", categoryService.findAll());
            return "product-form";
        }
        if (imageFile != null && !imageFile.isEmpty()) {
            String storedFilename = storageService.store(imageFile, "product");
            productForm.setImage(storedFilename);
        }
        Product saved = productService.saveFromForm(productForm);
        return "redirect:/products/" + saved.getId();
    }
}
