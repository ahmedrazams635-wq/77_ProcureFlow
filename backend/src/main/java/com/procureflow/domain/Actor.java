package com.procureflow.domain;

/** The authenticated caller, as far as authorization rules care. */
public record Actor(long userId, Role role, Long departmentId, Long supplierId) {
    public boolean inDepartment(Long id) { return departmentId != null && departmentId.equals(id); }
}
