package com.procureflow.activity;

import com.procureflow.domain.Role;
import com.procureflow.user.User;
import com.procureflow.user.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/** Notifications are written in the background, and only after the business transaction commits. */
@Component
@RequiredArgsConstructor
public class Notifier {
    private final ApplicationEventPublisher events;
    private final NotificationRepository notifications;
    private final UserRepository users;

    public record Event(List<Long> userIds, String message, String link) {}

    public void user(Long userId, String message, String link) {
        events.publishEvent(new Event(List.of(userId), message, link));
    }

    public void role(Role role, Long departmentId, String message, String link) {
        List<User> targets = role == Role.DEPARTMENT_MANAGER
                ? users.findByRoleAndDepartmentIdAndActiveTrue(role, departmentId)
                : users.findByRoleAndActiveTrue(role);
        events.publishEvent(new Event(targets.stream().map(User::getId).toList(), message, link));
    }

    public void supplier(Long supplierId, String message, String link) {
        events.publishEvent(new Event(users.findBySupplierIdAndActiveTrue(supplierId).stream().map(User::getId).toList(), message, link));
    }

    @Async
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deliver(Event event) {
        notifications.saveAll(event.userIds().stream().map(id -> {
            Notification n = new Notification();
            n.setUserId(id);
            n.setMessage(event.message().length() <= 300 ? event.message() : event.message().substring(0, 300));
            n.setLink(event.link());
            return n;
        }).toList());
    }
}
