package com.procureflow.requisition;

import com.procureflow.domain.Role;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "approval_steps")
@Getter @Setter @NoArgsConstructor
public class ApprovalStep {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requisitionId;
    private int round;
    private int level;
    @Enumerated(EnumType.STRING)
    private Role requiredRole;
    private String decision = "PENDING";
    private Long approverId;
    private String comment;
    private Instant decidedAt;
}
