package com.procureflow.activity;

import com.procureflow.domain.Actor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository logs;

    /** Joins the business transaction: the change and its audit entry commit or roll back together. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Actor actor, String action, String entityType, Long entityId, String detail) {
        AuditLog log = new AuditLog();
        log.setActorId(actor == null ? null : actor.userId());
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetail(detail == null || detail.length() <= 1000 ? detail : detail.substring(0, 1000));
        logs.save(log);
    }
}
