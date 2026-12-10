package com.restful.api.service.impl;

import com.restful.api.dto.PageResult;
import com.restful.api.entity.Category;
import com.restful.api.entity.Product;
import com.restful.api.repository.CategoryRepository;
import com.restful.api.repository.ProductRepository;
import com.restful.api.service.CategoryService;
import com.restful.api.util.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Autowired
    public CategoryServiceImpl(CategoryRepository categoryRepository,
                               ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Category findById(Long id) {
        if (id == null) {
            throw new ResourceNotFoundException("Category id không được null");
        }
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy Category với id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Category> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return categoryRepository.findByNameIgnoreCase(name.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Category> searchPaginated(String keyword, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = (size <= 0) ? 5 : Math.min(size, 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by("id").ascending());

        Page<Category> pageData;
        if (keyword != null && !keyword.isBlank()) {
            pageData = categoryRepository.findByNameContainingIgnoreCase(keyword.trim(), pageable);
        } else {
            pageData = categoryRepository.findAll(pageable);
        }
        return PageResult.from(pageData);
    }

    @Override
    public Category save(Category category) {
        return categoryRepository.save(category);
    }

    @Override
    public Category update(Long id, Category category) {
        Category existing = findById(id);
        existing.setName(category.getName());
        existing.setIcon(category.getIcon());
        return categoryRepository.save(existing);
    }

    @Override
    public void deleteById(Long id) {
        Category existing = findById(id);
        List<Product> linkedProducts = productRepository.findByCategoryId(id);
        if (!linkedProducts.isEmpty()) {
            for (Product product : linkedProducts) {
                product.setCategory(null);
            }
            productRepository.saveAll(linkedProducts);
        }
        categoryRepository.delete(existing);
    }
}
