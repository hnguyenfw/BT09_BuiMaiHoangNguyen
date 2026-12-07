package com.restful.api.util;

import com.restful.api.entity.Category;
import com.restful.api.entity.Product;
import com.restful.api.repository.CategoryRepository;
import com.restful.api.repository.ProductRepository;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Khởi tạo dữ liệu mẫu ban đầu khi cơ sở dữ liệu trống.
 */
@Component
public class SampleDataInitializer implements InitializingBean {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Autowired
    public SampleDataInitializer(CategoryRepository categoryRepository,
                                 ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Override
    public void afterPropertiesSet() {
        if (categoryRepository.count() > 0) {
            return;
        }

        Category men = categoryRepository.save(new Category("Quần Áo Nam", "category/men-fashion.png"));
        Category women = categoryRepository.save(new Category("Quần Áo Nữ", "category/women-fashion.png"));
        Category accessories = categoryRepository.save(new Category("Phụ Kiện Thời Trang", "category/accessories.png"));

        Product shirt = new Product("Áo Sơ Mi Oxford Nam", 35.0, "Chất liệu cotton thoáng mát, phom chuẩn công sở.", men);
        shirt.setImage("/images/placeholder.svg");
        productRepository.save(shirt);

        Product dress = new Product("Đầm Midi Lụa Cao Cấp", 59.0, "Thiết kế thanh lịch phù hợp dự tiệc và dạo phố.", women);
        dress.setImage("/images/placeholder.svg");
        productRepository.save(dress);

        Product watch = new Product("Đồng Hồ Dây Da Minimalist", 89.0, "Mặt kính chống xước, chống nước 5ATM.", accessories);
        watch.setImage("/images/placeholder.svg");
        productRepository.save(watch);
    }
}
