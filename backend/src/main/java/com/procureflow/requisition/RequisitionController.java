package com.procureflow.requisition;

import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import com.procureflow.domain.RequisitionStatus;
import com.procureflow.requisition.RequisitionDtos.*;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/requisitions")
@PreAuthorize("!hasRole('SUPPLIER')")
@RequiredArgsConstructor
public class RequisitionController {
    private final RequisitionService service;

    @GetMapping
    PageResponse<Summary> list(@AuthenticationPrincipal Actor actor, @RequestParam(required = false) String q,
                               @RequestParam(required = false) RequisitionStatus status,
                               @RequestParam(required = false) Long departmentId, @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String sort) {
        return service.list(actor, q, status, departmentId, page, size, sort);
    }

    @GetMapping("/approvals")
    List<Summary> approvals(@AuthenticationPrincipal Actor actor) { return service.approvalQueue(actor); }

    @GetMapping("/{id}")
    Detail detail(@AuthenticationPrincipal Actor actor, @PathVariable Long id) { return service.detail(actor, id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Detail create(@AuthenticationPrincipal Actor actor, @Valid @RequestBody Save body) { return service.create(actor, body); }

    @PutMapping("/{id}")
    Detail update(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody Save body) {
        return service.update(actor, id, body);
    }

    @PostMapping("/{id}/submit")
    Detail submit(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @RequestBody VersionOnly body) {
        return service.submit(actor, id, body.version());
    }

    @PostMapping("/{id}/decision")
    Detail decide(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody Decision body) {
        return service.decide(actor, id, body);
    }

    @PostMapping("/{id}/cancel")
    Detail cancel(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @RequestBody VersionOnly body) {
        return service.cancel(actor, id, body.version());
    }
}
