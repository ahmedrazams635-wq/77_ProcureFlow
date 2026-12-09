package com.procureflow.invoice;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.*;

@Entity
@Table(name = "invoices")
@Getter @Setter @NoArgsConstructor
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String supplierInvoiceNo;
    private Long supplierId;
    private Long purchaseOrderId;
    private LocalDate invoiceDate;
    private LocalDate dueDate;
    private BigDecimal total;
    @Enumerated(EnumType.STRING)
    private InvoiceStatus status;
    private String discrepancies;
    private String note;
    private Instant createdAt = Instant.now();
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "invoice_id", nullable = false)
    @OrderBy("id")
    private List<InvoiceLine> lines = new ArrayList<>();
    @ElementCollection
    @CollectionTable(name = "invoice_receipts", joinColumns = @JoinColumn(name = "invoice_id"))
    @Column(name = "goods_receipt_id")
    private Set<Long> receiptIds = new LinkedHashSet<>();
    @Version
    private long version;
}
