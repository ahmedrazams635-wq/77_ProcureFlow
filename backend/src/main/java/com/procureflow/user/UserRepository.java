package com.procureflow.user;

import com.procureflow.domain.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRoleAndActiveTrue(Role role);
    List<User> findByRoleAndDepartmentIdAndActiveTrue(Role role, Long departmentId);
    List<User> findBySupplierIdAndActiveTrue(Long supplierId);
}
