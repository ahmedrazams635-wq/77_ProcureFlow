package com.procureflow.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {
    boolean existsBySupplierIdAndSupplierInvoiceNo(Long supplierId, String supplierInvoiceNo);

    /** Quantity already claimed by invoices that passed matching or were approved. */
    @Query("select coalesce(sum(l.quantity), 0) from Invoice i join i.lines l where l.orderItemId = :item and i.status in :statuses and i.id <> :exclude")
    BigDecimal invoicedQuantity(@Param("item") Long orderItemId, @Param("statuses") Collection<InvoiceStatus> statuses,
                                @Param("exclude") Long excludeInvoiceId);

    List<Invoice> findByStatusInAndDueDate(Collection<InvoiceStatus> statuses, LocalDate dueDate);
}
