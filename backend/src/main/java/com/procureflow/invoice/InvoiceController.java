package com.procureflow.invoice;

import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import com.procureflow.invoice.InvoiceDtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invoices")
@PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','SUPPLIER')")
@RequiredArgsConstructor
public class InvoiceController {
    private static final String BUYERS = "hasAnyRole('ADMIN','PROCUREMENT_MANAGER')";
    private final InvoiceService service;

    @GetMapping
    PageResponse<Summary> list(@AuthenticationPrincipal Actor actor, @RequestParam(required = false) String q,
                               @RequestParam(required = false) InvoiceStatus status, @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String sort) {
        return service.list(actor, q, status, page, size, sort);
    }

    @GetMapping("/{id}")
    Detail detail(@AuthenticationPrincipal Actor actor, @PathVariable Long id) { return service.detail(actor, id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Detail register(@AuthenticationPrincipal Actor actor, @Valid @RequestBody Register body) { return service.register(actor, body); }

    @PostMapping("/{id}/match")
    @PreAuthorize(BUYERS)
    Detail rematch(@AuthenticationPrincipal Actor actor, @PathVariable Long id) { return service.rematch(actor, id); }

    @PostMapping("/{id}/status")
    @PreAuthorize(BUYERS)
    Detail act(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody Action body) {
        return service.act(actor, id, body);
    }
}
