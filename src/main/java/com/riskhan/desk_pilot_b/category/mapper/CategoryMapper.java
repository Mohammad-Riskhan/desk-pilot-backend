package com.riskhan.desk_pilot_b.category.mapper;

import com.riskhan.desk_pilot_b.category.dto.CategoryResponse;
import com.riskhan.desk_pilot_b.category.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDefaultPriority());
    }
}
