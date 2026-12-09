package com.procureflow.domain;

/** Resource-level authorization: which records a caller may see. */
public final class AccessPolicy {
    private AccessPolicy() {}

    public static boolean seesAllDepartments(Actor a) {
        return a.role() == Role.ADMIN || a.role() == Role.PROCUREMENT_MANAGER;
    }

    public static boolean canViewRequisition(Actor a, long departmentId, long requesterId) {
        if (seesAllDepartments(a)) return true;
        return switch (a.role()) {
            case DEPARTMENT_MANAGER -> a.inDepartment(departmentId);
            case EMPLOYEE -> a.userId() == requesterId;
            default -> false;
        };
    }

    public static boolean canViewOrder(Actor a, long departmentId, long supplierId, OrderStatus status) {
        if (seesAllDepartments(a)) return true;
        return switch (a.role()) {
            case SUPPLIER -> status != OrderStatus.DRAFT && a.supplierId() != null && a.supplierId() == supplierId;
            case DEPARTMENT_MANAGER -> a.inDepartment(departmentId);
            default -> false;
        };
    }

    public static boolean canViewSupplier(Actor a, long supplierId) {
        if (a.role() == Role.SUPPLIER) return a.supplierId() != null && a.supplierId() == supplierId;
        return true;
    }

    public static boolean canManageSupplier(Actor a, long supplierId) {
        return seesAllDepartments(a) || (a.role() == Role.SUPPLIER && canViewSupplier(a, supplierId));
    }
}
