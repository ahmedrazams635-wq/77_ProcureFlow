package com.procureflow.requisition;

import com.procureflow.domain.RequisitionStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.*;

@Entity
@Table(name = "requisitions")
@Getter @Setter @NoArgsConstructor
public class Requisition {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String number;
    private String title;
    private String justification;
    private Long departmentId;
    private Long requesterId;
    @Enumerated(EnumType.STRING)
    private RequisitionStatus status = RequisitionStatus.DRAFT;
    private BigDecimal total = BigDecimal.ZERO;
    private LocalDate neededBy;
    private Instant submittedAt;
    private Instant createdAt = Instant.now();
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "requisition_id", nullable = false)
    @OrderBy("id")
    private List<RequisitionItem> items = new ArrayList<>();
    @Version
    private long version;
}
