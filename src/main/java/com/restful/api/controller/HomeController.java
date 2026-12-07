package com.restful.api.controller;

import com.restful.api.service.CategoryService;
import com.restful.api.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Web MVC Controller điều hướng trang chủ và trang quản trị AJAX.
 */
@Controller
public class HomeController {

    private final CategoryService categoryService;
    private final ProductService productService;

    @Autowired
    public HomeController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @GetMapping({"/", "/home"})
    public String index(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("products", productService.findAll());
        return "home";
    }

    @GetMapping("/ajax")
    public String ajaxManager(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        return "ajax";
    }
}
