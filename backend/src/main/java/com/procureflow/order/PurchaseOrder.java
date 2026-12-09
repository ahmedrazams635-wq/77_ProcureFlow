package com.procureflow.order;

import com.procureflow.domain.OrderStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.*;

@Entity
@Table(name = "purchase_orders")
@Getter @Setter @NoArgsConstructor
public class PurchaseOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String number;
    private Long requisitionId;
    private Long supplierId;
    private Long departmentId;
    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.DRAFT;
    private BigDecimal subtotal;
    private BigDecimal taxTotal;
    private BigDecimal total;
    private LocalDate expectedDate;
    private Long createdBy;
    private Instant createdAt = Instant.now();
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    @OrderBy("id")
    private List<PurchaseOrderItem> items = new ArrayList<>();
    @Version
    private long version;
}
