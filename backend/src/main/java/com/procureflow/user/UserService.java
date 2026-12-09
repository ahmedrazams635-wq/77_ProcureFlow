package com.procureflow.user;

import static com.procureflow.common.Queries.*;

import com.procureflow.activity.AuditService;
import com.procureflow.common.ApiException;
import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import com.procureflow.domain.Role;
import com.procureflow.user.UserDtos.*;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public PageResponse<UserView> list(String q, Role role, int page, int size, String sort) {
        return PageResponse.of(users.findAll(filter(q, role), page(page, size, sort, Set.of("id", "email", "fullName", "role"))), UserView::of);
    }

    private static org.springframework.data.jpa.domain.Specification<User> filter(String q, Role role) {
        return com.procureflow.common.Queries.<User>search(q, "email", "fullName").and(eq("role", role));
    }

    public UserView create(Actor actor, CreateUser r) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) throw ApiException.conflict("Email is already registered");
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(r.password()));
        apply(u, r.fullName(), r.role(), r.departmentId(), r.supplierId());
        users.save(u);
        audit.record(actor, "USER_CREATED", "User", u.getId(), u.getRole().name());
        return UserView.of(u);
    }

    public UserView update(Actor actor, Long id, UpdateUser r) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
        ApiException.checkVersion(r.version(), u.getVersion());
        if (id.equals(actor.userId()) && (!r.active() || r.role() != u.getRole()))
            throw ApiException.badRequest("You cannot deactivate yourself or change your own role");
        apply(u, r.fullName(), r.role(), r.departmentId(), r.supplierId());
        u.setActive(r.active());
        if (!r.active()) tokens.revokeAll(id);
        users.flush();
        audit.record(actor, "USER_UPDATED", "User", id, r.role() + (r.active() ? "" : " (deactivated)"));
        return UserView.of(u);
    }

    private void apply(User u, String name, Role role, Long departmentId, Long supplierId) {
        if ((role == Role.EMPLOYEE || role == Role.DEPARTMENT_MANAGER) && departmentId == null)
            throw ApiException.badRequest("This role requires a department");
        if (role == Role.SUPPLIER && supplierId == null) throw ApiException.badRequest("Supplier users require a supplier");
        u.setFullName(name.trim());
        u.setRole(role);
        u.setDepartmentId(role == Role.SUPPLIER ? null : departmentId);
        u.setSupplierId(role == Role.SUPPLIER ? supplierId : null);
    }

    @Cacheable("departments")
    @Transactional(readOnly = true)
    public List<DepartmentView> departments() {
        return departments.findAll(Sort.by("name")).stream().map(DepartmentView::of).toList();
    }

    @CacheEvict(cacheNames = "departments", allEntries = true)
    public DepartmentView saveDepartment(Actor actor, Long id, DepartmentRequest r) {
        Department d = id == null ? new Department() : departments.findById(id).orElseThrow(() -> ApiException.notFound("Department"));
        if (id != null) ApiException.checkVersion(r.version(), d.getVersion());
        d.setCode(r.code().trim().toUpperCase(Locale.ROOT));
        d.setName(r.name().trim());
        d.setAnnualBudget(r.annualBudget());
        departments.saveAndFlush(d);
        audit.record(actor, "DEPARTMENT_SAVED", "Department", d.getId(), d.getCode() + " budget " + d.getAnnualBudget());
        return DepartmentView.of(d);
    }
}
