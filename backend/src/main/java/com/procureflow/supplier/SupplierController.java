package com.procureflow.supplier;

import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import com.procureflow.supplier.SupplierDtos.*;
import jakarta.validation.Valid;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/suppliers")
@RequiredArgsConstructor
public class SupplierController {
    private static final String BUYERS = "hasAnyRole('ADMIN','PROCUREMENT_MANAGER')";
    private final SupplierService service;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    Summary register(@Valid @RequestBody Registration body) { return service.register(body); }

    @GetMapping
    PageResponse<Summary> list(@AuthenticationPrincipal Actor actor, @RequestParam(required = false) String q,
                               @RequestParam(required = false) SupplierStatus status, @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String sort) {
        return service.list(actor, q, status, page, size, sort);
    }

    @GetMapping("/{id}")
    Detail detail(@AuthenticationPrincipal Actor actor, @PathVariable Long id) { return service.detail(actor, id); }

    @PutMapping("/{id}")
    Summary update(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody Profile body) {
        return service.update(actor, id, body);
    }

    @PostMapping("/{id}/status")
    @PreAuthorize(BUYERS)
    Summary status(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody StatusChange body) {
        return service.changeStatus(actor, id, body);
    }

    @PostMapping("/{id}/ratings")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(BUYERS)
    void rate(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody Rating body) {
        service.rate(actor, id, body);
    }

    @PostMapping("/{id}/contacts")
    @ResponseStatus(HttpStatus.CREATED)
    Contact addContact(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @Valid @RequestBody ContactRequest body) {
        return service.addContact(actor, id, body);
    }

    @DeleteMapping("/{id}/contacts/{contactId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeContact(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @PathVariable Long contactId) {
        service.removeContact(actor, id, contactId);
    }

    @PostMapping(path = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Document upload(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @RequestPart("file") MultipartFile file)
            throws IOException {
        return service.upload(actor, id, file.getOriginalFilename(), file.getContentType(), file.getBytes());
    }

    @GetMapping("/{id}/documents/{documentId}")
    ResponseEntity<byte[]> download(@AuthenticationPrincipal Actor actor, @PathVariable Long id, @PathVariable Long documentId) {
        var d = service.download(actor, id, documentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(d.name(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(d.contentType())).body(d.content());
    }
}
