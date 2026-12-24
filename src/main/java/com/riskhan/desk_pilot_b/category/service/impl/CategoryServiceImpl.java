package com.riskhan.desk_pilot_b.category.service.impl;

import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.audit.service.AuditService;
import com.riskhan.desk_pilot_b.category.dto.CategoryRequest;
import com.riskhan.desk_pilot_b.category.dto.CategoryResponse;
import com.riskhan.desk_pilot_b.category.entity.Category;
import com.riskhan.desk_pilot_b.category.mapper.CategoryMapper;
import com.riskhan.desk_pilot_b.category.repository.CategoryRepository;
import com.riskhan.desk_pilot_b.category.service.CategoryService;
import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.common.exception.ResourceNotFoundException;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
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
    private final AuditService auditService;

    @Override
    public List<CategoryResponse> list(UUID tenantId) {
        return categoryRepository.findByTenantIdOrderByName(tenantId).stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse create(CategoryRequest request, CurrentUser user) {
        Category category = new Category();
        category.setTenantId(user.tenantId());
        save(category, request);
        audit(category, AuditAction.CATEGORY_CREATED, null, category.getDefaultPriority().name(), user);
        return categoryMapper.toResponse(category);
    }

    @Override
    @Transactional
    public CategoryResponse update(UUID id, CategoryRequest request, CurrentUser user) {
        Category category = getById(id, user.tenantId());
        String name = category.getName();
        String priority = category.getDefaultPriority().name();
        save(category, request);
        audit(category, AuditAction.CATEGORY_RENAMED, name, category.getName(), user);
        audit(category, AuditAction.CATEGORY_PRIORITY_CHANGED, priority, category.getDefaultPriority().name(), user);
        return categoryMapper.toResponse(category);
    }

    private void audit(Category category, AuditAction action, String before, String after, CurrentUser user) {
        auditService.recordChange(user.tenantId(), user.id(), action, category.getName(), before, after);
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

    private void save(Category category, CategoryRequest request) {
        String name = request.name().trim();
        categoryRepository.findByNameIgnoreCaseAndTenantId(name, category.getTenantId())
                .filter(existing -> !existing.getId().equals(category.getId()))
                .ifPresent(existing -> {
                    throw new BusinessRuleException("CATEGORY_NAME_TAKEN", "A category with this name already exists");
                });
        category.setName(name);
        category.setDefaultPriority(request.defaultPriority());
        categoryRepository.save(category);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("CATEGORY_NOT_FOUND", "Category not found");
    }
}
