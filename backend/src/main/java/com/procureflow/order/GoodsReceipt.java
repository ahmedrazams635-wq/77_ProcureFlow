package com.procureflow.order;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.*;

@Entity
@Table(name = "goods_receipts")
@Getter @Setter @NoArgsConstructor
public class GoodsReceipt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String number;
    private Long purchaseOrderId;
    private Long receivedBy;
    private String note;
    private Instant receivedAt = Instant.now();
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "goods_receipt_id", nullable = false)
    @OrderBy("id")
    private List<GoodsReceiptLine> lines = new ArrayList<>();
}
