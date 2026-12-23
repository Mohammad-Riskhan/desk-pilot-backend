package com.riskhan.desk_pilot_b.category.service.impl;

import com.riskhan.desk_pilot_b.category.dto.CategoryRequest;
import com.riskhan.desk_pilot_b.category.dto.CategoryResponse;
import com.riskhan.desk_pilot_b.category.entity.Category;
import com.riskhan.desk_pilot_b.category.mapper.CategoryMapper;
import com.riskhan.desk_pilot_b.category.repository.CategoryRepository;
import com.riskhan.desk_pilot_b.category.service.CategoryService;
import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.common.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Override
    public List<CategoryResponse> list(UUID tenantId) {
        return categoryRepository.findByTenantIdOrderByName(tenantId).stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request, UUID tenantId) {
        Category category = new Category();
        category.setTenantId(tenantId);
        return save(category, request);
    }

    @Override
    @Transactional
    public CategoryResponse update(UUID id, CategoryRequest request, UUID tenantId) {
        return save(getById(id, tenantId), request);
    }

    @Override
    public Category getById(UUID id, UUID tenantId) {
        return categoryRepository.findByIdAndTenantId(id, tenantId).orElseThrow(CategoryServiceImpl::notFound);
    }

    @Override
    public void checkAllExist(Set<UUID> ids, UUID tenantId) {
        if (!ids.isEmpty() && categoryRepository.countByIdInAndTenantId(ids, tenantId) != ids.size()) {
            throw notFound();
        }
    }

    private CategoryResponse save(Category category, CategoryRequest request) {
        String name = request.name().trim();
        categoryRepository.findByNameIgnoreCaseAndTenantId(name, category.getTenantId())
                .filter(existing -> !existing.getId().equals(category.getId()))
                .ifPresent(existing -> {
                    throw new BusinessRuleException("CATEGORY_NAME_TAKEN", "A category with this name already exists");
                });
        category.setName(name);
        category.setDefaultPriority(request.defaultPriority());
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("CATEGORY_NOT_FOUND", "Category not found");
    }
}
