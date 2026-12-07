package com.restful.api.dto;

import javax.validation.constraints.NotBlank;

/**
 * DTO hứng dữ liệu Category từ HTML Form hoặc JSON RequestBody.
 */
public class CategoryForm {

    private Long id;

    @NotBlank(message = "Tên danh mục không được để trống")
    private String name;

    private String icon;

    public CategoryForm() {
    }

    public CategoryForm(String name, String icon) {
        this.name = name;
        this.icon = icon;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}
