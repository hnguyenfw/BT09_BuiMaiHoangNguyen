package com.restful.api.service;

import com.restful.api.dto.ProductForm;
import com.restful.api.entity.Product;
import java.util.List;

public interface ProductService {

    List<Product> findAll();

    List<Product> search(String keyword);

    Product findById(Long id);

    Product save(Product product);

    Product saveFromForm(ProductForm form);

    Product updateFromForm(Long id, ProductForm form);

    void deleteById(Long id);
}
