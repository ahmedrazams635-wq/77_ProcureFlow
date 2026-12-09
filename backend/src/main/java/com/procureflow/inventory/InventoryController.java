package com.procureflow.inventory;

import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory")
@PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER','DEPARTMENT_MANAGER')")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService service;

    public record Adjustment(@NotNull @Pattern(regexp = "ISSUE|ADJUSTMENT") String type,
                             @NotNull @Digits(integer = 8, fraction = 2) BigDecimal quantity,
                             @NotBlank @Size(max = 60) String reference, long version) {}

    @GetMapping
    PageResponse<InventoryService.View> list(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String sort) {
        return service.list(q, page, size, sort);
    }

    @GetMapping("/{id}/movements")
    PageResponse<InventoryService.Movement> movements(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return service.history(id, page, size);
    }

    @PostMapping("/{id}/adjustments")
    @PreAuthorize("hasAnyRole('ADMIN','PROCUREMENT_MANAGER')")
    InventoryService.View adjust(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody Adjustment body) {
        return service.adjust(actor, id, body.type(), body.quantity(), body.reference(), body.version());
    }
}
