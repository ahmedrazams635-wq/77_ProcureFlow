package com.procureflow.order;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;

@Entity
@Table(name = "goods_receipt_lines")
@Getter @Setter @NoArgsConstructor
public class GoodsReceiptLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderItemId;
    private BigDecimal accepted;
    private BigDecimal damaged;
    private BigDecimal rejected;
    private String reason;
}
