package com.restful.api.service;

import com.restful.api.dto.PageResult;
import com.restful.api.entity.Category;
import java.util.List;
import java.util.Optional;

public interface CategoryService {

    List<Category> findAll();

    Category findById(Long id);

    Optional<Category> findByName(String name);

    PageResult<Category> searchPaginated(String keyword, int page, int size);

    Category save(Category category);

    Category update(Long id, Category category);

    void deleteById(Long id);
}
