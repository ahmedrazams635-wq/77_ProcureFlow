package com.procureflow.order;

import com.procureflow.domain.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record PriceLine(@NotBlank String sku, @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 2) BigDecimal unitPrice,
                            @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal taxRate) {}
    public record Create(@NotNull Long requisitionId, @NotNull Long supplierId, @FutureOrPresent LocalDate expectedDate,
                         @NotEmpty List<@Valid PriceLine> prices) {}
    public record StatusChange(@NotNull OrderStatus status, long version) {}
    public record ReceiptLine(@NotNull Long orderItemId,
                              @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal accepted,
                              @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal damaged,
                              @NotNull @DecimalMin("0") @Digits(integer = 8, fraction = 2) BigDecimal rejected,
                              @Size(max = 300) String reason) {}
    public record Receive(@Size(max = 500) String note, @NotEmpty List<@Valid ReceiptLine> lines, long version) {}

    public record Summary(Long id, String number, Long requisitionId, Long supplierId, Long departmentId, OrderStatus status,
                          BigDecimal total, LocalDate expectedDate, Instant createdAt, long version) {
        public static Summary of(PurchaseOrder o) {
            return new Summary(o.getId(), o.getNumber(), o.getRequisitionId(), o.getSupplierId(), o.getDepartmentId(),
                    o.getStatus(), o.getTotal(), o.getExpectedDate(), o.getCreatedAt(), o.getVersion());
        }
    }
    public record Item(Long id, String sku, String description, BigDecimal quantity, BigDecimal unitPrice,
                       BigDecimal taxRate, BigDecimal receivedQuantity) {}
    public record Receipt(Long id, String number, String note, Instant receivedAt, List<ReceiptLine> lines) {}
    public record Detail(Summary summary, String supplierName, BigDecimal subtotal, BigDecimal taxTotal,
                         List<Item> items, List<Receipt> receipts, List<OrderStatus> allowedTransitions) {}
}
