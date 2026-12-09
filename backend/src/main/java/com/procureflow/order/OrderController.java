package com.procureflow.order;

import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import com.procureflow.domain.OrderStatus;
import com.procureflow.order.OrderDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService service;

    @GetMapping
    PageResponse<Summary> list(@AuthenticationPrincipal Actor actor, @RequestParam(required = false) String q,
                               @RequestParam(required = false) OrderStatus status, @RequestParam(required = false) Long supplierId,
                               @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
                               @RequestParam(required = false) String sort) {
        return service.list(actor, q, status, supplierId, page, size, sort);
    }

    @GetMapping("/{id}")
    Detail detail(@AuthenticationPrincipal Actor actor, @PathVariable Long id) { return service.detail(actor, id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    Detail create(@AuthenticationPrincipal Actor actor, @Valid @RequestBody Create body) { return service.create(actor, body); }

    @PostMapping("/{id}/status")
    Detail status(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody StatusChange body) {
        return service.changeStatus(actor, id, body);
    }

    @PostMapping("/{id}/receipts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','DEPARTMENT_MANAGER')")
    Detail receive(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody Receive body) {
        return service.receive(actor, id, body);
    }

    @GetMapping("/{id}/document")
    ResponseEntity<byte[]> document(@AuthenticationPrincipal Actor actor, @PathVariable Long id) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"purchase-order-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF).body(service.document(actor, id));
    }
}
