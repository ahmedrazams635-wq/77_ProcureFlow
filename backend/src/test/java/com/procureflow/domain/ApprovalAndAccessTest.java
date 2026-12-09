package com.procureflow.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApprovalAndAccessTest {
    private final Actor manager = new Actor(3, Role.DEPARTMENT_MANAGER, 1L, null);
    private final Actor employee = new Actor(4, Role.EMPLOYEE, 1L, null);
    private final Actor supplier = new Actor(6, Role.SUPPLIER, null, 2L);

    @Test void chainGrowsWithValue() {
        assertEquals(List.of(Role.DEPARTMENT_MANAGER), ApprovalPolicy.chainFor(new BigDecimal("4999.99")));
        assertEquals(2, ApprovalPolicy.chainFor(new BigDecimal("5000")).size());
        assertEquals(3, ApprovalPolicy.chainFor(new BigDecimal("50000")).size());
    }

    @Test void managerApprovesOnlyOwnDepartmentAndNeverOwnRequest() {
        assertTrue(ApprovalPolicy.canDecide(Role.DEPARTMENT_MANAGER, manager, 4, 1));
        assertFalse(ApprovalPolicy.canDecide(Role.DEPARTMENT_MANAGER, manager, 4, 2));
        assertFalse(ApprovalPolicy.canDecide(Role.DEPARTMENT_MANAGER, manager, 3, 1));
        assertFalse(ApprovalPolicy.canDecide(Role.PROCUREMENT_MANAGER, manager, 4, 1));
        assertFalse(ApprovalPolicy.canDecide(Role.ADMIN, new Actor(1, Role.ADMIN, null, null), 1, 1));
    }

    @Test void recordsAreIsolatedByDepartmentOwnerAndSupplier() {
        assertTrue(AccessPolicy.canViewRequisition(employee, 1, 4));
        assertFalse(AccessPolicy.canViewRequisition(employee, 1, 99));
        assertFalse(AccessPolicy.canViewRequisition(manager, 2, 99));
        assertFalse(AccessPolicy.canViewRequisition(supplier, 1, 4));
        assertTrue(AccessPolicy.canViewOrder(supplier, 1, 2, OrderStatus.ISSUED));
        assertFalse(AccessPolicy.canViewOrder(supplier, 1, 2, OrderStatus.DRAFT));
        assertFalse(AccessPolicy.canViewOrder(supplier, 1, 1, OrderStatus.ISSUED));
        assertFalse(AccessPolicy.canViewSupplier(supplier, 1));
        assertFalse(AccessPolicy.canManageSupplier(employee, 1));
    }

    @Test void statusLifecycles() {
        assertTrue(OrderStatus.DRAFT.canBecome(OrderStatus.ISSUED));
        assertFalse(OrderStatus.DRAFT.receivable());
        assertTrue(OrderStatus.PARTIALLY_RECEIVED.receivable());
        assertFalse(OrderStatus.CLOSED.canBecome(OrderStatus.CANCELLED));
        assertTrue(RequisitionStatus.REJECTED.editable());
        assertFalse(RequisitionStatus.PENDING_APPROVAL.editable());
        assertFalse(RequisitionStatus.ORDERED.cancellable());
    }
}
