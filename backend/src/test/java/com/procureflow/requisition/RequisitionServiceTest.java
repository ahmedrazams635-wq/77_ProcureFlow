package com.procureflow.requisition;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.procureflow.activity.AuditService;
import com.procureflow.activity.Notifier;
import com.procureflow.common.ApiException;
import com.procureflow.domain.Actor;
import com.procureflow.domain.Role;
import com.procureflow.user.Department;
import com.procureflow.user.DepartmentRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class RequisitionServiceTest {
    @Mock RequisitionRepository requisitions;
    @Mock ApprovalStepRepository steps;
    @Mock DepartmentRepository departments;
    @Mock AuditService audit;
    @Mock Notifier notifier;
    @InjectMocks RequisitionService service;

    private final Actor employee = new Actor(4, Role.EMPLOYEE, 1L, null);

    private Requisition draft(long requester, String total) {
        Requisition r = new Requisition();
        r.setId(10L);
        r.setDepartmentId(1L);
        r.setRequesterId(requester);
        r.setTotal(new BigDecimal(total));
        return r;
    }

    @Test
    void submissionOverBudgetIsRejectedAndCreatesNoApprovals() {
        Department d = new Department();
        d.setId(1L);
        d.setAnnualBudget(new BigDecimal("1000"));
        when(requisitions.findById(10L)).thenReturn(Optional.of(draft(4, "900")));
        when(departments.lockById(1L)).thenReturn(Optional.of(d));
        when(requisitions.committed(eq(1L), any(), any())).thenReturn(new BigDecimal("200"));

        ApiException e = assertThrows(ApiException.class, () -> service.submit(employee, 10L, 0));

        assertEquals(HttpStatus.CONFLICT, e.status());
        verifyNoInteractions(notifier);
        verify(steps, never()).save(any());
    }

    @Test
    void otherEmployeesRequisitionLooksMissing() {
        when(requisitions.findById(10L)).thenReturn(Optional.of(draft(99, "10")));
        ApiException e = assertThrows(ApiException.class, () -> service.detail(employee, 10L));
        assertEquals(HttpStatus.NOT_FOUND, e.status());
    }

    @Test
    void staleVersionIsAConflict() {
        when(requisitions.findById(10L)).thenReturn(Optional.of(draft(4, "10")));
        ApiException e = assertThrows(ApiException.class, () -> service.cancel(employee, 10L, 7));
        assertEquals(HttpStatus.CONFLICT, e.status());
    }
}
