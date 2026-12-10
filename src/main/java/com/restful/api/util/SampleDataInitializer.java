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

        Category footwear = categoryRepository.save(new Category("Giày Dép Thời Trang", "category/footwear.png"));
        Category bags = categoryRepository.save(new Category("Túi Xách & Ví Da", "category/bags-wallets.png"));
        Category sportswear = categoryRepository.save(new Category("Đồ Thể Thao", "category/sportswear.png"));

        Product socks = new Product("Tất Cổ Cao Cotton Thể Thao", 14.5, "Co giãn 4 chiều, thấm hút mồ hôi vượt trội khi vận động.", sportswear);
        socks.setImage("/images/placeholder.svg");
        productRepository.save(socks);

        Product polo = new Product("Áo Thun Polo Basic Nam", 22.0, "Vải cá sấu Pique mềm mịn, trẻ trung năng động.", men);
        polo.setImage("/images/placeholder.svg");
        productRepository.save(polo);

        Product skirt = new Product("Chân Váy Xếp Ly Công Sở", 29.9, "Phom chữ A tôn dáng, dễ phối cùng áo sơ mi và blazer.", women);
        skirt.setImage("/images/placeholder.svg");
        productRepository.save(skirt);

        Product wallet = new Product("Ví Da Bò Saffiano Mỏng Nhẹ", 44.0, "Chế tác thủ công từ da thật, nhiều ngăn đựng thẻ tiện dụng.", bags);
        wallet.setImage("/images/placeholder.svg");
        productRepository.save(wallet);

        Product sneaker = new Product("Giày Sneaker Da Trắng Classic", 75.0, "Đế cao su êm ái, phong cách tối giản dễ phối mọi trang phục.", footwear);
        sneaker.setImage("/images/placeholder.svg");
        productRepository.save(sneaker);

        Product toteBag = new Product("Túi Xách Tote Da Cao Cấp", 129.0, "Thiết kế sang trọng, sức chứa rộng rãi cho laptop 14 inch.", bags);
        toteBag.setImage("/images/placeholder.svg");
        productRepository.save(toteBag);
    }
}
