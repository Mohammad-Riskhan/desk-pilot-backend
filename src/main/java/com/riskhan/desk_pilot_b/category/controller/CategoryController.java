package com.riskhan.desk_pilot_b.category.controller;

import com.riskhan.desk_pilot_b.category.dto.CategoryRequest;
import com.riskhan.desk_pilot_b.category.dto.CategoryResponse;
import com.riskhan.desk_pilot_b.category.service.CategoryService;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /** Open to every role, because customers choose a category for a ticket. Not paginated: the list is short. */
    @GetMapping
    public List<CategoryResponse> list(@AuthenticationPrincipal CurrentUser user) {
        return categoryService.list(user.tenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public CategoryResponse create(
            @Valid @RequestBody CategoryRequest request, @AuthenticationPrincipal CurrentUser user) {
        return categoryService.create(request, user.tenantId());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public CategoryResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody CategoryRequest request,
            @AuthenticationPrincipal CurrentUser user) {
        return categoryService.update(id, request, user.tenantId());
    }
}
