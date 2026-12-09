package com.procureflow.invoice;

import static com.procureflow.common.Queries.*;

import com.procureflow.activity.AuditService;
import com.procureflow.activity.Notifier;
import com.procureflow.common.ApiException;
import com.procureflow.common.PageResponse;
import com.procureflow.domain.*;
import com.procureflow.invoice.InvoiceDtos.*;
import com.procureflow.order.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class InvoiceService {
    private static final Set<InvoiceStatus> CLAIMING = Set.of(InvoiceStatus.MATCHED, InvoiceStatus.APPROVED, InvoiceStatus.PAID);

    private final InvoiceRepository invoices;
    private final PurchaseOrderRepository orders;
    private final GoodsReceiptRepository receipts;
    private final AuditService audit;
    private final Notifier notifier;

    @Transactional(readOnly = true)
    public PageResponse<Summary> list(Actor actor, String q, InvoiceStatus status, int page, int size, String sort) {
        Specification<Invoice> scope = switch (actor.role()) {
            case ADMIN, PROCUREMENT_MANAGER -> all();
            case SUPPLIER -> eq("supplierId", actor.supplierId());
            default -> none();
        };
        return PageResponse.of(invoices.findAll(scope.and(search(q, "supplierInvoiceNo")).and(eq("status", status)),
                page(page, size, sort, Set.of("id", "dueDate", "total", "status"))), Summary::of);
    }

    @Transactional(readOnly = true)
    public Detail detail(Actor actor, Long id) { return toDetail(visible(actor, id)); }

    @CacheEvict(cacheNames = "reports", allEntries = true)
    public Detail register(Actor actor, Register body) {
        // locking the order serialises matching, so two invoices cannot claim the same received goods
        PurchaseOrder order = orders.lockById(body.purchaseOrderId())
                .filter(o -> AccessPolicy.canViewOrder(actor, o.getDepartmentId(), o.getSupplierId(), o.getStatus()))
                .orElseThrow(() -> ApiException.notFound("Purchase order"));
        if (order.getStatus() == OrderStatus.DRAFT || order.getStatus() == OrderStatus.CANCELLED)
            throw ApiException.conflict("This order cannot be invoiced");
        if (body.dueDate().isBefore(body.invoiceDate())) throw ApiException.badRequest("Due date is before invoice date");
        String number = body.supplierInvoiceNo().trim();
        if (invoices.existsBySupplierIdAndSupplierInvoiceNo(order.getSupplierId(), number))
            throw ApiException.conflict("This supplier invoice number is already registered");
        Set<Long> orderReceipts = receipts.findByPurchaseOrderIdOrderById(order.getId()).stream()
                .map(GoodsReceipt::getId).collect(Collectors.toSet());
        if (!orderReceipts.containsAll(body.receiptIds())) throw ApiException.badRequest("Receipts must belong to the order");
        if (body.lines().stream().map(Line::orderItemId).distinct().count() != body.lines().size())
            throw ApiException.badRequest("Each order line may appear only once");

        Invoice inv = new Invoice();
        inv.setSupplierInvoiceNo(number);
        inv.setSupplierId(order.getSupplierId());
        inv.setPurchaseOrderId(order.getId());
        inv.setInvoiceDate(body.invoiceDate());
        inv.setDueDate(body.dueDate());
        inv.getReceiptIds().addAll(body.receiptIds());
        for (Line l : body.lines()) {
            InvoiceLine line = new InvoiceLine();
            line.setOrderItemId(l.orderItemId());
            line.setQuantity(l.quantity());
            line.setUnitPrice(l.unitPrice());
            line.setTaxRate(l.taxRate());
            inv.getLines().add(line);
        }
        inv.setTotal(Money.totals(body.lines().stream().map(l -> new Money.Line(l.quantity(), l.unitPrice(), l.taxRate())).toList()).total());
        applyMatch(inv, order, -1L);
        invoices.save(inv);
        audit.record(actor, "INVOICE_REGISTERED", "Invoice", inv.getId(), number + " " + inv.getStatus());
        notifier.role(Role.PROCUREMENT_MANAGER, null, "Invoice " + number + (inv.getStatus() == InvoiceStatus.MATCHED
                ? " passed three-way matching" : " has matching discrepancies"), "/invoices/" + inv.getId());
        return toDetail(inv);
    }

    /** Re-runs matching, for example after the missing goods have arrived. */
    @CacheEvict(cacheNames = "reports", allEntries = true)
    public Detail rematch(Actor actor, Long id) {
        Invoice inv = visible(actor, id);
        if (inv.getStatus() != InvoiceStatus.DISCREPANCY && inv.getStatus() != InvoiceStatus.MATCHED)
            throw ApiException.conflict("Only open invoices can be matched again");
        PurchaseOrder order = orders.lockById(inv.getPurchaseOrderId()).orElseThrow(() -> ApiException.notFound("Purchase order"));
        receipts.findByPurchaseOrderIdOrderById(order.getId()).forEach(g -> inv.getReceiptIds().add(g.getId()));
        applyMatch(inv, order, id);
        invoices.flush();
        audit.record(actor, "INVOICE_REMATCHED", "Invoice", id, inv.getStatus().name());
        return toDetail(inv);
    }

    @CacheEvict(cacheNames = "reports", allEntries = true)
    public Detail act(Actor actor, Long id, Action body) {
        Invoice inv = visible(actor, id);
        ApiException.checkVersion(body.version(), inv.getVersion());
        boolean ok = switch (body.status()) {
            case APPROVED -> inv.getStatus() == InvoiceStatus.MATCHED;
            case PAID -> inv.getStatus() == InvoiceStatus.APPROVED; // bookkeeping only, no money moves
            case REJECTED -> inv.getStatus() == InvoiceStatus.MATCHED || inv.getStatus() == InvoiceStatus.DISCREPANCY;
            default -> false;
        };
        if (!ok) throw ApiException.conflict("Cannot move a " + inv.getStatus() + " invoice to " + body.status());
        if (body.status() == InvoiceStatus.REJECTED && (body.note() == null || body.note().isBlank()))
            throw ApiException.badRequest("A reason is required");
        inv.setStatus(body.status());
        inv.setNote(body.note());
        invoices.flush();
        audit.record(actor, "INVOICE_" + body.status(), "Invoice", id, body.note());
        notifier.supplier(inv.getSupplierId(), "Invoice " + inv.getSupplierInvoiceNo() + " is " + body.status(), "/invoices/" + id);
        return toDetail(inv);
    }

    @Scheduled(cron = "0 0 6 * * *")
    public void remindDueSoon() {
        invoices.findByStatusInAndDueDate(Set.of(InvoiceStatus.MATCHED, InvoiceStatus.DISCREPANCY, InvoiceStatus.APPROVED),
                        LocalDate.now().plusDays(3))
                .forEach(i -> notifier.role(Role.PROCUREMENT_MANAGER, null,
                        "Invoice " + i.getSupplierInvoiceNo() + " is due in 3 days", "/invoices/" + i.getId()));
    }

    private void applyMatch(Invoice inv, PurchaseOrder order, Long exclude) {
        Map<Long, PurchaseOrderItem> items = order.getItems().stream().collect(Collectors.toMap(PurchaseOrderItem::getId, Function.identity()));
        Map<Long, BigDecimal> accepted = new HashMap<>();
        receipts.findByPurchaseOrderIdOrderById(order.getId()).stream().filter(g -> inv.getReceiptIds().contains(g.getId()))
                .flatMap(g -> g.getLines().stream())
                .forEach(l -> accepted.merge(l.getOrderItemId(), l.getAccepted(), BigDecimal::add));
        List<ThreeWayMatcher.Input> inputs = inv.getLines().stream().map(l -> {
            PurchaseOrderItem item = items.get(l.getOrderItemId());
            if (item == null) throw ApiException.badRequest("Line does not belong to the order");
            BigDecimal prior = invoices.invoicedQuantity(item.getId(), CLAIMING, exclude);
            // available = what the linked receipts accepted, capped by what is still unclaimed across the whole order
            BigDecimal open = item.getReceivedQuantity().subtract(prior).min(accepted.getOrDefault(item.getId(), BigDecimal.ZERO));
            return new ThreeWayMatcher.Input(item.getSku(), item.getUnitPrice(), item.getTaxRate(),
                    open.max(BigDecimal.ZERO), BigDecimal.ZERO, l.getQuantity(), l.getUnitPrice(), l.getTaxRate());
        }).toList();
        List<String> problems = ThreeWayMatcher.match(inputs);
        inv.setStatus(problems.isEmpty() ? InvoiceStatus.MATCHED : InvoiceStatus.DISCREPANCY);
        inv.setDiscrepancies(problems.isEmpty() ? null : String.join("\n", problems));
    }

    private Invoice visible(Actor actor, Long id) {
        return invoices.findById(id).filter(i -> AccessPolicy.seesAllDepartments(actor)
                        || (actor.role() == Role.SUPPLIER && i.getSupplierId().equals(actor.supplierId())))
                .orElseThrow(() -> ApiException.notFound("Invoice"));
    }

    private Detail toDetail(Invoice i) {
        return new Detail(Summary.of(i),
                i.getLines().stream().map(l -> new Line(l.getOrderItemId(), l.getQuantity(), l.getUnitPrice(), l.getTaxRate())).toList(),
                new LinkedHashSet<>(i.getReceiptIds()),
                i.getDiscrepancies() == null ? List.of() : List.of(i.getDiscrepancies().split("\n")), i.getNote());
    }
}
