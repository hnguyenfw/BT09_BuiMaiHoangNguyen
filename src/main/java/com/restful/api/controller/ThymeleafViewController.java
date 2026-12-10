package com.restful.api.controller;

import com.restful.api.service.CategoryService;
import com.restful.api.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web MVC Controller điều hướng các giao diện Thymeleaf kết nối GraphQL (/thymeleaf).
 */
@Controller
@RequestMapping("/thymeleaf")
public class ThymeleafViewController {

    private final CategoryService categoryService;
    private final ProductService productService;

    @Autowired
    public ThymeleafViewController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @GetMapping({"", "/", "/home"})
    public String home(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("initialProductsCount", productService.findAll().size());
        return "thymeleaf/home";
    }

    @GetMapping("/manage")
    public String manage(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        return "thymeleaf/manage";
    }
}
