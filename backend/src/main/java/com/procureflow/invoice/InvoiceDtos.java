package com.procureflow.invoice;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class InvoiceDtos {
    private InvoiceDtos() {}

    public record Line(@NotNull Long orderItemId,
                       @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal quantity,
                       @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 2) BigDecimal unitPrice,
                       @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal taxRate) {}
    public record Register(@NotNull Long purchaseOrderId, @NotBlank @Size(max = 60) String supplierInvoiceNo,
                           @NotNull @PastOrPresent LocalDate invoiceDate, @NotNull LocalDate dueDate,
                           @NotEmpty List<@Valid Line> lines, @NotEmpty Set<@NotNull Long> receiptIds) {}
    public record Action(@NotNull InvoiceStatus status, @Size(max = 500) String note, long version) {}
    public record Summary(Long id, String supplierInvoiceNo, Long supplierId, Long purchaseOrderId, LocalDate invoiceDate,
                          LocalDate dueDate, BigDecimal total, InvoiceStatus status, boolean overdue, long version) {
        static Summary of(Invoice i) {
            boolean open = i.getStatus() != InvoiceStatus.PAID && i.getStatus() != InvoiceStatus.REJECTED;
            return new Summary(i.getId(), i.getSupplierInvoiceNo(), i.getSupplierId(), i.getPurchaseOrderId(), i.getInvoiceDate(),
                    i.getDueDate(), i.getTotal(), i.getStatus(), open && i.getDueDate().isBefore(LocalDate.now()), i.getVersion());
        }
    }
    public record Detail(Summary summary, List<Line> lines, Set<Long> receiptIds, List<String> discrepancies, String note) {}
}
