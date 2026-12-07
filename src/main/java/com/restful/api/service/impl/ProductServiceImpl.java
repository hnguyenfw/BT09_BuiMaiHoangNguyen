package com.restful.api.service.impl;

import com.restful.api.dto.ProductForm;
import com.restful.api.entity.Category;
import com.restful.api.entity.Product;
import com.restful.api.repository.CategoryRepository;
import com.restful.api.repository.ProductRepository;
import com.restful.api.service.ProductService;
import com.restful.api.util.ResourceNotFoundException;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Autowired
    public ProductServiceImpl(ProductRepository productRepository,
                              CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return productRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return productRepository.findAll();
        }
        return productRepository.findByNameContainingIgnoreCase(keyword.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public Product findById(Long id) {
        if (id == null) {
            throw new ResourceNotFoundException("Product id không được null");
        }
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Product với id: " + id));
    }

    @Override
    public Product save(Product product) {
        if (product.getCategory() != null && product.getCategory().getId() != null) {
            Long catId = product.getCategory().getId();
            Category managed = categoryRepository.findById(catId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Category với id: " + catId));
            product.setCategory(managed);
        }
        return productRepository.save(product);
    }

    @Override
    public Product saveFromForm(ProductForm form) {
        Product product = (form.getId() != null) ? findById(form.getId()) : new Product();
        applyFormToEntity(form, product);
        return productRepository.save(product);
    }

    @Override
    public Product updateFromForm(Long id, ProductForm form) {
        Product existing = findById(id);
        applyFormToEntity(form, existing);
        return productRepository.save(existing);
    }

    private void applyFormToEntity(ProductForm form, Product product) {
        product.setName(form.getName());
        product.setPrice(form.getPrice());
        product.setDescription(form.getDescription());
        if (form.getImage() != null && !form.getImage().isBlank()) {
            product.setImage(form.getImage());
        }
        if (form.getCategoryId() != null) {
            Category category = categoryRepository.findById(form.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Không tìm thấy Category với id: " + form.getCategoryId()));
            product.setCategory(category);
        } else {
            product.setCategory(null);
        }
    }

    @Override
    public void deleteById(Long id) {
        Product existing = findById(id);
        productRepository.delete(existing);
    }
}
