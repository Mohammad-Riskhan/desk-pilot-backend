package com.riskhan.desk_pilot_b.user.repository;

import com.riskhan.desk_pilot_b.user.entity.Role;
import com.riskhan.desk_pilot_b.user.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<User> findByEmailAndTenantId(String email, UUID tenantId);

    boolean existsByEmailAndTenantId(String email, UUID tenantId);

    List<User> findByTenantIdAndRoleOrderByFullName(UUID tenantId, Role role);

    /** The search text must be lower case. An empty text matches everyone. */
    @Query("""
            select u from User u
            where u.tenantId = :tenantId and u.role in :roles
              and (locate(:search, lower(u.fullName)) > 0 or locate(:search, u.email) > 0)
            order by lower(u.fullName), u.id
            """)
    Page<User> search(UUID tenantId, Collection<Role> roles, String search, Pageable pageable);
}
