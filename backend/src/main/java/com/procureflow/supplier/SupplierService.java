package com.procureflow.supplier;

import static com.procureflow.common.Queries.*;

import com.procureflow.activity.AuditService;
import com.procureflow.activity.Notifier;
import com.procureflow.common.ApiException;
import com.procureflow.common.PageResponse;
import com.procureflow.domain.*;
import com.procureflow.supplier.SupplierDtos.*;
import com.procureflow.user.User;
import com.procureflow.user.UserRepository;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@Transactional
@RequiredArgsConstructor
public class SupplierService {
    private final SupplierRepository suppliers;
    private final SupplierContactRepository contacts;
    private final SupplierDocumentRepository documents;
    private final SupplierEventRepository events;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final DocumentStorage storage;
    private final AuditService audit;
    private final Notifier notifier;

    public record Download(String name, String contentType, byte[] content) {}

    /** Public self-registration: creates the company, first contact and login together, or nothing. */
    public Summary register(Registration r) {
        String email = r.loginEmail().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email) || suppliers.existsByTaxId(r.company().taxId().trim()))
            throw ApiException.conflict("A supplier or user with these details already exists");
        Supplier s = new Supplier();
        apply(s, r.company());
        suppliers.save(s);
        User u = new User();
        u.setEmail(email);
        u.setFullName(r.contactName().trim());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(Role.SUPPLIER);
        u.setSupplierId(s.getId());
        users.save(u);
        saveContact(s.getId(), new ContactRequest(r.contactName(), email, r.company().phone(), "Primary contact"));
        event(s.getId(), "STATUS", s.getStatus().name(), null, "Registered", null);
        audit.record(null, "SUPPLIER_REGISTERED", "Supplier", s.getId(), s.getName());
        notifier.role(Role.PROCUREMENT_MANAGER, null, "New supplier awaiting verification: " + s.getName(), "/suppliers/" + s.getId());
        return Summary.of(s);
    }

    @Transactional(readOnly = true)
    public PageResponse<Summary> list(Actor actor, String q, SupplierStatus status, int page, int size, String sort) {
        Specification<Supplier> spec = Specification.<Supplier>where(search(q, "name", "taxId", "category")).and(eq("status", status));
        if (actor.role() == Role.SUPPLIER) spec = spec.and(eq("id", actor.supplierId()));
        return PageResponse.of(suppliers.findAll(spec, page(page, size, sort, Set.of("id", "name", "status", "category"))), Summary::of);
    }

    @Transactional(readOnly = true)
    public Detail detail(Actor actor, Long id) {
        Supplier s = visible(actor, id);
        boolean manage = AccessPolicy.canManageSupplier(actor, id);
        return new Detail(Summary.of(s), s.getPhone(), s.getAddress(),
                contacts.findBySupplierIdOrderByName(id).stream()
                        .map(c -> new Contact(c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.getPosition())).toList(),
                manage ? documents.findBySupplierIdOrderByUploadedAtDesc(id).stream().map(SupplierService::view).toList() : java.util.List.of(),
                events.findBySupplierIdOrderByCreatedAtDesc(id).stream()
                        .map(e -> new History(e.getEventType(), e.getStatus(), e.getRating(), e.getComment(), e.getCreatedAt())).toList());
    }

    public Summary update(Actor actor, Long id, Profile r) {
        Supplier s = managed(actor, id);
        ApiException.checkVersion(r.version(), s.getVersion());
        if (actor.role() == Role.SUPPLIER && !s.getTaxId().equals(r.taxId().trim()))
            throw ApiException.forbidden("Tax ID changes must be made by procurement");
        apply(s, r);
        suppliers.flush();
        audit.record(actor, "SUPPLIER_UPDATED", "Supplier", id, s.getName());
        return Summary.of(s);
    }

    public Summary changeStatus(Actor actor, Long id, StatusChange r) {
        Supplier s = visible(actor, id);
        ApiException.checkVersion(r.version(), s.getVersion());
        if (!s.getStatus().next().contains(r.status()))
            throw ApiException.conflict("Cannot move a " + s.getStatus() + " supplier to " + r.status());
        if (r.status() == SupplierStatus.VERIFIED && !documents.existsBySupplierId(id))
            throw ApiException.conflict("Upload at least one document before verification");
        if ((r.status() == SupplierStatus.REJECTED || r.status() == SupplierStatus.SUSPENDED) && (r.comment() == null || r.comment().isBlank()))
            throw ApiException.badRequest("A comment is required");
        s.setStatus(r.status());
        suppliers.flush();
        event(id, "STATUS", r.status().name(), null, r.comment(), actor.userId());
        audit.record(actor, "SUPPLIER_" + r.status(), "Supplier", id, r.comment());
        notifier.supplier(id, "Your supplier status is now " + r.status(), "/suppliers/" + id);
        return Summary.of(s);
    }

    public void rate(Actor actor, Long id, Rating r) {
        visible(actor, id);
        event(id, "RATING", null, r.rating(), r.comment(), actor.userId());
        audit.record(actor, "SUPPLIER_RATED", "Supplier", id, r.rating() + "/5");
    }

    public Contact addContact(Actor actor, Long id, ContactRequest r) {
        managed(actor, id);
        SupplierContact c = saveContact(id, r);
        audit.record(actor, "SUPPLIER_CONTACT_ADDED", "Supplier", id, c.getName());
        return new Contact(c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.getPosition());
    }

    public void removeContact(Actor actor, Long id, Long contactId) {
        managed(actor, id);
        SupplierContact c = contacts.findById(contactId).filter(x -> x.getSupplierId().equals(id))
                .orElseThrow(() -> ApiException.notFound("Contact"));
        contacts.delete(c);
        audit.record(actor, "SUPPLIER_CONTACT_REMOVED", "Supplier", id, c.getName());
    }

    public Document upload(Actor actor, Long id, String fileName, String contentType, byte[] content) {
        managed(actor, id);
        FileRules.validate(contentType, content);
        SupplierDocument d = new SupplierDocument();
        d.setSupplierId(id);
        d.setOriginalName(FileRules.safeName(fileName));
        d.setContentType(contentType);
        d.setSizeBytes(content.length);
        d.setUploadedBy(actor.userId());
        String stored = storage.save(content);
        d.setStoredName(stored);
        // the file system is not transactional, so remove the file if the database write rolls back
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) storage.delete(stored);
            }
        });
        documents.save(d);
        audit.record(actor, "SUPPLIER_DOCUMENT_UPLOADED", "Supplier", id, d.getOriginalName());
        return view(d);
    }

    @Transactional(readOnly = true)
    public Download download(Actor actor, Long id, Long documentId) {
        managed(actor, id);
        SupplierDocument d = documents.findById(documentId).filter(x -> x.getSupplierId().equals(id))
                .orElseThrow(() -> ApiException.notFound("Document"));
        return new Download(d.getOriginalName(), d.getContentType(), storage.read(d.getStoredName()));
    }

    private static Document view(SupplierDocument d) {
        return new Document(d.getId(), d.getOriginalName(), d.getContentType(), d.getSizeBytes(), d.getUploadedAt());
    }

    private Supplier visible(Actor actor, Long id) {
        return suppliers.findById(id).filter(s -> AccessPolicy.canViewSupplier(actor, s.getId()))
                .orElseThrow(() -> ApiException.notFound("Supplier"));
    }

    private Supplier managed(Actor actor, Long id) {
        Supplier s = visible(actor, id);
        if (!AccessPolicy.canManageSupplier(actor, id)) throw ApiException.forbidden("You cannot manage this supplier");
        return s;
    }

    private void apply(Supplier s, Profile r) {
        s.setName(r.name().trim());
        s.setTaxId(r.taxId().trim());
        s.setEmail(r.email().trim());
        s.setPhone(r.phone());
        s.setAddress(r.address());
        s.setCategory(r.category());
    }

    private SupplierContact saveContact(Long supplierId, ContactRequest r) {
        SupplierContact c = new SupplierContact();
        c.setSupplierId(supplierId);
        c.setName(r.name().trim());
        c.setEmail(r.email().trim());
        c.setPhone(r.phone());
        c.setPosition(r.position());
        return contacts.save(c);
    }

    private void event(Long supplierId, String type, String status, Integer rating, String comment, Long actorId) {
        SupplierEvent e = new SupplierEvent();
        e.setSupplierId(supplierId);
        e.setEventType(type);
        e.setStatus(status);
        e.setRating(rating);
        e.setComment(comment);
        e.setActorId(actorId);
        events.save(e);
    }
}
