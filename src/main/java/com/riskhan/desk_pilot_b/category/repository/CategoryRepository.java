package com.riskhan.desk_pilot_b.category.repository;

import com.riskhan.desk_pilot_b.category.entity.Category;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findByTenantIdOrderByName(UUID tenantId);

    Optional<Category> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Category> findByNameIgnoreCaseAndTenantId(String name, UUID tenantId);

    long countByIdInAndTenantId(Collection<UUID> ids, UUID tenantId);
}
