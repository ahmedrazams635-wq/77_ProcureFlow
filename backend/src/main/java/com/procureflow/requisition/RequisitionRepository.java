package com.procureflow.requisition;

import com.procureflow.domain.RequisitionStatus;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface RequisitionRepository extends JpaRepository<Requisition, Long>, JpaSpecificationExecutor<Requisition> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Requisition r where r.id = :id")
    Optional<Requisition> lockById(@Param("id") Long id);

    List<Requisition> findByStatusOrderBySubmittedAt(RequisitionStatus status);

    @Query("select coalesce(sum(r.total), 0) from Requisition r where r.departmentId = :dept and r.status in :statuses and r.submittedAt >= :since")
    BigDecimal committed(@Param("dept") Long departmentId, @Param("statuses") Collection<RequisitionStatus> statuses,
                         @Param("since") Instant since);

    @Query(value = "select nextval('requisition_no_seq')", nativeQuery = true)
    long nextNumber();
}
