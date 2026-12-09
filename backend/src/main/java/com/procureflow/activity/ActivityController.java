package com.procureflow.activity;

import static com.procureflow.common.Queries.*;

import com.procureflow.common.ApiException;
import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ActivityController {
    private final NotificationRepository notifications;
    private final AuditLogRepository logs;

    public record NotificationView(Long id, String message, String link, boolean read, Instant createdAt) {
        static NotificationView of(Notification n) {
            return new NotificationView(n.getId(), n.getMessage(), n.getLink(), n.isRead(), n.getCreatedAt());
        }
    }

    public record AuditView(Long id, Long actorId, String action, String entityType, Long entityId, String detail, Instant createdAt) {}

    @GetMapping("/notifications")
    PageResponse<NotificationView> list(@AuthenticationPrincipal Actor actor, @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(notifications.findByUserId(actor.userId(), page(page, size, null, Set.of())), NotificationView::of);
    }

    @GetMapping("/notifications/unread-count")
    Map<String, Long> unread(@AuthenticationPrincipal Actor actor) {
        return Map.of("count", notifications.countByUserIdAndReadFalse(actor.userId()));
    }

    @PatchMapping("/notifications/{id}")
    @Transactional
    public void mark(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @RequestParam boolean read) {
        Notification n = notifications.findById(id).filter(x -> x.getUserId().equals(actor.userId()))
                .orElseThrow(() -> ApiException.notFound("Notification"));
        n.setRead(read);
    }

    @PostMapping("/notifications/read-all")
    @Transactional
    public void readAll(@AuthenticationPrincipal Actor actor) { notifications.markAllRead(actor.userId()); }

    @GetMapping("/audit")
    @PreAuthorize("hasRole('ADMIN')")
    PageResponse<AuditView> audit(@RequestParam(required = false) String entityType, @RequestParam(required = false) Long entityId,
                                 @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "25") int size) {
        Specification<AuditLog> spec = Specification.<AuditLog>where(eq("entityType", entityType))
                .and(eq("entityId", entityId)).and(search(q, "action", "detail"));
        return PageResponse.of(logs.findAll(spec, page(page, size, null, Set.of())),
                l -> new AuditView(l.getId(), l.getActorId(), l.getAction(), l.getEntityType(), l.getEntityId(), l.getDetail(), l.getCreatedAt()));
    }
}
