package com.procureflow.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Multi-level approval chain: the higher the value, the more sign-offs are required. */
public final class ApprovalPolicy {
    public static final BigDecimal PROCUREMENT_THRESHOLD = new BigDecimal("5000");
    public static final BigDecimal ADMIN_THRESHOLD = new BigDecimal("50000");

    private ApprovalPolicy() {}

    public static List<Role> chainFor(BigDecimal total) {
        List<Role> chain = new ArrayList<>(List.of(Role.DEPARTMENT_MANAGER));
        if (total.compareTo(PROCUREMENT_THRESHOLD) >= 0) chain.add(Role.PROCUREMENT_MANAGER);
        if (total.compareTo(ADMIN_THRESHOLD) >= 0) chain.add(Role.ADMIN);
        return chain;
    }

    /** Separation of duties: nobody approves their own request, at any level. */
    public static boolean canDecide(Role required, Actor actor, long requesterId, long departmentId) {
        if (actor.userId() == requesterId) return false;
        if (actor.role() == Role.ADMIN) return true;
        if (actor.role() != required) return false;
        return required != Role.DEPARTMENT_MANAGER || actor.inDepartment(departmentId);
    }
}
