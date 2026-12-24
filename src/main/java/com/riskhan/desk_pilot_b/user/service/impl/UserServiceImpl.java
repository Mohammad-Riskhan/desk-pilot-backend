package com.riskhan.desk_pilot_b.user.service.impl;

import com.riskhan.desk_pilot_b.audit.entity.AuditAction;
import com.riskhan.desk_pilot_b.audit.service.AuditService;
import com.riskhan.desk_pilot_b.category.dto.CategoryResponse;
import com.riskhan.desk_pilot_b.category.service.CategoryService;
import com.riskhan.desk_pilot_b.common.dto.PageResponse;
import com.riskhan.desk_pilot_b.common.exception.BusinessRuleException;
import com.riskhan.desk_pilot_b.common.exception.ResourceNotFoundException;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.user.dto.AgentOption;
import com.riskhan.desk_pilot_b.user.dto.CreateStaffRequest;
import com.riskhan.desk_pilot_b.user.dto.UpdateStaffRequest;
import com.riskhan.desk_pilot_b.user.dto.UserGroup;
import com.riskhan.desk_pilot_b.user.dto.UserListItem;
import com.riskhan.desk_pilot_b.user.entity.Role;
import com.riskhan.desk_pilot_b.user.entity.User;
import com.riskhan.desk_pilot_b.user.mapper.UserMapper;
import com.riskhan.desk_pilot_b.user.repository.UserRepository;
import com.riskhan.desk_pilot_b.user.service.UserService;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final int PAGE_SIZE = 20;

    private final UserRepository userRepository;
    private final CategoryService categoryService;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Override
    @Transactional
    public User create(UUID tenantId, String fullName, String email, String password, Role role) {
        String normalizedEmail = normalize(email);
        if (userRepository.existsByEmailAndTenantId(normalizedEmail, tenantId)) {
            throw new BusinessRuleException("EMAIL_TAKEN", "This email is already registered with this company");
        }
        User user = new User();
        user.setTenantId(tenantId);
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        return userRepository.save(user);
    }

    @Override
    public Optional<User> findByCredentials(UUID tenantId, String email, String password) {
        return userRepository.findByEmailAndTenantId(normalize(email), tenantId)
                .filter(user -> passwordEncoder.matches(password, user.getPasswordHash()));
    }

    @Override
    public User getById(UUID id, UUID tenantId) {
        return userRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
    }

    @Override
    public User getCustomerByEmail(String email, UUID tenantId) {
        return Optional.ofNullable(email)
                .flatMap(value -> userRepository.findByEmailAndTenantId(normalize(value), tenantId))
                .filter(user -> user.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CUSTOMER_NOT_FOUND", "No customer is registered with this email"));
    }

    @Override
    public User getAgent(UUID id, UUID tenantId) {
        return userRepository.findByIdAndTenantId(id, tenantId)
                .filter(user -> user.getRole() == Role.AGENT)
                .orElseThrow(() -> new ResourceNotFoundException("AGENT_NOT_FOUND", "Agent not found"));
    }

    @Override
    public List<AgentOption> listAgents(UUID tenantId) {
        return userRepository.findByTenantIdAndRoleOrderByFullName(tenantId, Role.AGENT).stream()
                .map(user -> new AgentOption(user.getId(), user.getFullName(), user.isAvailable()))
                .toList();
    }

    @Override
    public Optional<User> findAgentForNewTicket(UUID tenantId, UUID categoryId) {
        return userRepository.findAgentsForNewTicket(tenantId, categoryId, Limit.of(1)).stream().findFirst();
    }

    @Override
    public List<User> getEscalationContacts(UUID tenantId) {
        List<User> leaders = userRepository.findByTenantIdAndRoleOrderByFullName(tenantId, Role.TEAM_LEADER);
        return leaders.isEmpty()
                ? userRepository.findByTenantIdAndRoleOrderByFullName(tenantId, Role.COMPANY_ADMIN)
                : leaders;
    }

    @Override
    @Transactional
    public void setAvailable(UUID id, boolean available, UUID tenantId) {
        getById(id, tenantId).setAvailable(available);
    }

    @Override
    public PageResponse<UserListItem> list(UserGroup group, String search, int page, UUID tenantId) {
        return PageResponse.of(
                userRepository.search(
                        tenantId, group.getRoles(), normalize(search), PageRequest.of(page, PAGE_SIZE)),
                userMapper::toListItem);
    }

    @Override
    @Transactional
    public UserListItem createStaff(CreateStaffRequest request, CurrentUser admin) {
        User user = create(
                admin.tenantId(),
                request.fullName(),
                request.email(),
                request.password(),
                request.role().toRole());
        setCategories(user, request.categoryIds());
        audit(user, AuditAction.USER_CREATED, null, user.getRole().name(), admin);
        return userMapper.toListItem(user);
    }

    @Override
    @Transactional
    public UserListItem updateStaff(UUID id, UpdateStaffRequest request, CurrentUser admin) {
        User user = getById(id, admin.tenantId());
        if (user.getRole() != Role.AGENT && user.getRole() != Role.TEAM_LEADER) {
            throw new BusinessRuleException("USER_NOT_EDITABLE", "Only agents and team leaders can be changed");
        }
        String name = user.getFullName();
        String role = user.getRole().name();
        String categories = categoryNames(user);
        user.setFullName(request.fullName().trim());
        user.setRole(request.role().toRole());
        setCategories(user, request.categoryIds());
        audit(user, AuditAction.USER_RENAMED, name, user.getFullName(), admin);
        audit(user, AuditAction.USER_ROLE_CHANGED, role, user.getRole().name(), admin);
        audit(user, AuditAction.USER_CATEGORIES_CHANGED, categories, categoryNames(user), admin);
        return userMapper.toListItem(user);
    }

    private void audit(User user, AuditAction action, String before, String after, CurrentUser admin) {
        auditService.recordChange(admin.tenantId(), admin.id(), action, user.getFullName(), before, after);
    }

    private String categoryNames(User user) {
        return categoryService.list(user.getTenantId()).stream()
                .filter(category -> user.getCategoryIds().contains(category.id()))
                .map(CategoryResponse::name)
                .collect(Collectors.joining(", "));
    }

    private void setCategories(User user, Set<UUID> categoryIds) {
        user.getCategoryIds().clear();
        if (user.getRole() == Role.AGENT) {
            categoryService.checkAllExist(categoryIds, user.getTenantId());
            user.getCategoryIds().addAll(categoryIds);
        }
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
