package com.procureflow.requisition;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;

@Entity
@Table(name = "requisition_items")
@Getter @Setter @NoArgsConstructor
public class RequisitionItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String sku;
    private String description;
    private BigDecimal quantity;
    private BigDecimal estimatedUnitPrice;
}
