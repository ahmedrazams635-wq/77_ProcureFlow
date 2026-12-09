package com.procureflow.requisition;

import com.procureflow.domain.RequisitionStatus;
import com.procureflow.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class RequisitionDtos {
    private RequisitionDtos() {}

    public record Item(@NotBlank @Pattern(regexp = "[A-Za-z0-9-]{1,40}", message = "letters, digits and dashes only") String sku,
                       @NotBlank @Size(max = 200) String description,
                       @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal quantity,
                       @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 2) BigDecimal estimatedUnitPrice) {}
    public record Save(@NotBlank @Size(max = 160) String title, @Size(max = 1000) String justification, Long departmentId,
                       @FutureOrPresent LocalDate neededBy, @NotEmpty @Size(max = 50) List<@Valid Item> items, long version) {}
    public record Decision(boolean approve, @Size(max = 500) String comment, long version) {}
    public record VersionOnly(long version) {}
    public record Summary(Long id, String number, String title, Long departmentId, Long requesterId,
                          RequisitionStatus status, BigDecimal total, LocalDate neededBy, long version) {
        static Summary of(Requisition r) {
            return new Summary(r.getId(), r.getNumber(), r.getTitle(), r.getDepartmentId(), r.getRequesterId(),
                    r.getStatus(), r.getTotal(), r.getNeededBy(), r.getVersion());
        }
    }
    public record Step(int round, int level, Role requiredRole, String decision, Long approverId, String comment, Instant decidedAt) {}
    public record Detail(Summary summary, String justification, List<Item> items, List<Step> approvals,
                         BigDecimal departmentBudgetRemaining, boolean canDecide) {}
}
