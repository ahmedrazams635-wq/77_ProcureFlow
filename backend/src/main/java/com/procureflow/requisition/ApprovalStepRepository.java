package com.procureflow.requisition;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, Long> {
    List<ApprovalStep> findByRequisitionIdOrderByRoundAscLevelAsc(Long requisitionId);
    Optional<ApprovalStep> findFirstByRequisitionIdAndDecisionOrderByRoundDescLevelAsc(Long requisitionId, String decision);
}
