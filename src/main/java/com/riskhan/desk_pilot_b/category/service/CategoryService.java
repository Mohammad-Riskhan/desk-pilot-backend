package com.riskhan.desk_pilot_b.category.service;

import com.riskhan.desk_pilot_b.category.dto.CategoryRequest;
import com.riskhan.desk_pilot_b.category.dto.CategoryResponse;
import com.riskhan.desk_pilot_b.category.entity.Category;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface CategoryService {

    List<CategoryResponse> list(UUID tenantId);

    CategoryResponse create(CategoryRequest request, UUID tenantId);

    CategoryResponse update(UUID id, CategoryRequest request, UUID tenantId);

    Category getById(UUID id, UUID tenantId);

    /** Throws ResourceNotFoundException unless every id is a category of this company. */
    void checkAllExist(Set<UUID> ids, UUID tenantId);
}
