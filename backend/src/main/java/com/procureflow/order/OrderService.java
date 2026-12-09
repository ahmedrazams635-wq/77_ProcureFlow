package com.procureflow.order;

import static com.procureflow.common.Queries.*;

import com.procureflow.activity.AuditService;
import com.procureflow.activity.Notifier;
import com.procureflow.common.ApiException;
import com.procureflow.common.PageResponse;
import com.procureflow.domain.*;
import com.procureflow.inventory.InventoryService;
import com.procureflow.order.OrderDtos.*;
import com.procureflow.requisition.Requisition;
import com.procureflow.requisition.RequisitionItem;
import com.procureflow.requisition.RequisitionRepository;
import com.procureflow.supplier.Supplier;
import com.procureflow.supplier.SupplierRepository;
import com.procureflow.supplier.SupplierStatus;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class OrderService {
    /** An order may exceed the approved estimate by at most 10%, otherwise it needs a new approval. */
    private static final BigDecimal MAX_OVERRUN = new BigDecimal("1.10");

    private final PurchaseOrderRepository orders;
    private final GoodsReceiptRepository receipts;
    private final RequisitionRepository requisitions;
    private final SupplierRepository suppliers;
    private final InventoryService inventory;
    private final AuditService audit;
    private final Notifier notifier;

    @Transactional(readOnly = true)
    public PageResponse<Summary> list(Actor actor, String q, OrderStatus status, Long supplierId, int page, int size, String sort) {
        Specification<PurchaseOrder> spec = scope(actor).and(search(q, "number")).and(eq("status", status)).and(eq("supplierId", supplierId));
        return PageResponse.of(orders.findAll(spec, page(page, size, sort, Set.of("id", "number", "total", "status", "createdAt"))), Summary::of);
    }

    @Transactional(readOnly = true)
    public Detail detail(Actor actor, Long id) {
        return toDetail(actor, orders.findById(id).filter(o -> visible(actor, o)).orElseThrow(() -> ApiException.notFound("Purchase order")));
    }

    @CacheEvict(cacheNames = "reports", allEntries = true)
    public Detail create(Actor actor, Create body) {
        Requisition r = requisitions.lockById(body.requisitionId()).orElseThrow(() -> ApiException.notFound("Requisition"));
        if (r.getStatus() != RequisitionStatus.APPROVED) throw ApiException.conflict("Only approved requisitions can be ordered");
        Supplier s = suppliers.findById(body.supplierId()).orElseThrow(() -> ApiException.notFound("Supplier"));
        if (s.getStatus() != SupplierStatus.APPROVED) throw ApiException.conflict("The supplier is not approved");
        Map<String, PriceLine> prices = body.prices().stream().collect(Collectors.toMap(
                p -> p.sku().toUpperCase(Locale.ROOT), Function.identity(),
                (a, b) -> { throw ApiException.badRequest("Duplicate price for " + a.sku()); }));
        PurchaseOrder o = new PurchaseOrder();
        o.setNumber("PO-%06d".formatted(orders.nextNumber()));
        o.setRequisitionId(r.getId());
        o.setSupplierId(s.getId());
        o.setDepartmentId(r.getDepartmentId());
        o.setExpectedDate(body.expectedDate());
        o.setCreatedBy(actor.userId());
        List<Money.Line> lines = new ArrayList<>();
        for (RequisitionItem ri : r.getItems()) {
            PriceLine p = prices.get(ri.getSku());
            if (p == null) throw ApiException.badRequest("Missing price for " + ri.getSku());
            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setSku(ri.getSku());
            item.setDescription(ri.getDescription());
            item.setQuantity(ri.getQuantity());
            item.setUnitPrice(p.unitPrice());
            item.setTaxRate(p.taxRate());
            o.getItems().add(item);
            lines.add(new Money.Line(ri.getQuantity(), p.unitPrice(), p.taxRate()));
        }
        Money.Totals totals = Money.totals(lines);
        if (totals.subtotal().compareTo(r.getTotal().multiply(MAX_OVERRUN)) > 0)
            throw ApiException.conflict("Order value exceeds the approved estimate by more than 10%");
        o.setSubtotal(totals.subtotal());
        o.setTaxTotal(totals.tax());
        o.setTotal(totals.total());
        orders.save(o);
        r.setStatus(RequisitionStatus.ORDERED);
        audit.record(actor, "ORDER_CREATED", "PurchaseOrder", o.getId(), o.getNumber() + " from " + r.getNumber());
        notifier.user(r.getRequesterId(), o.getNumber() + " was created for " + r.getNumber(), "/orders/" + o.getId());
        return toDetail(actor, o);
    }

    @CacheEvict(cacheNames = "reports", allEntries = true)
    public Detail changeStatus(Actor actor, Long id, StatusChange body) {
        PurchaseOrder o = orders.lockById(id).filter(x -> visible(actor, x)).orElseThrow(() -> ApiException.notFound("Purchase order"));
        ApiException.checkVersion(body.version(), o.getVersion());
        if (!allowed(actor, o).contains(body.status()))
            throw ApiException.conflict("You cannot move this order from " + o.getStatus() + " to " + body.status());
        o.setStatus(body.status());
        if (body.status() == OrderStatus.CANCELLED) {
            requisitions.findById(o.getRequisitionId()).ifPresent(r -> r.setStatus(RequisitionStatus.APPROVED));
        }
        orders.flush();
        audit.record(actor, "ORDER_" + body.status(), "PurchaseOrder", id, o.getNumber());
        String message = o.getNumber() + " is now " + body.status();
        if (actor.role() == Role.SUPPLIER) notifier.role(Role.PROCUREMENT_MANAGER, null, message, "/orders/" + id);
        else if (body.status() != OrderStatus.DRAFT) notifier.supplier(o.getSupplierId(), message, "/orders/" + id);
        return toDetail(actor, o);
    }

    /** Receipt, order progress, inventory and audit trail change in one transaction. */
    @CacheEvict(cacheNames = "reports", allEntries = true)
    public Detail receive(Actor actor, Long id, Receive body) {
        PurchaseOrder o = orders.lockById(id).filter(x -> visible(actor, x)).orElseThrow(() -> ApiException.notFound("Purchase order"));
        ApiException.checkVersion(body.version(), o.getVersion());
        if (!o.getStatus().receivable()) throw ApiException.conflict("Goods cannot be received for a " + o.getStatus() + " order");
        Map<Long, PurchaseOrderItem> items = o.getItems().stream().collect(Collectors.toMap(PurchaseOrderItem::getId, Function.identity()));
        GoodsReceipt receipt = new GoodsReceipt();
        receipt.setNumber("GR-%06d".formatted(receipts.nextNumber()));
        receipt.setPurchaseOrderId(id);
        receipt.setReceivedBy(actor.userId());
        receipt.setNote(body.note());
        for (ReceiptLine l : body.lines()) {
            PurchaseOrderItem item = items.get(l.orderItemId());
            if (item == null) throw ApiException.badRequest("Line does not belong to this order");
            item.setReceivedQuantity(ReceiptRules.applyReceipt(item.getQuantity(), item.getReceivedQuantity(),
                    l.accepted(), l.damaged(), l.rejected(), l.reason()));
            GoodsReceiptLine line = new GoodsReceiptLine();
            line.setOrderItemId(item.getId());
            line.setAccepted(l.accepted());
            line.setDamaged(l.damaged());
            line.setRejected(l.rejected());
            line.setReason(l.reason());
            receipt.getLines().add(line);
            inventory.receive(actor, item.getSku(), item.getDescription(), l.accepted(), l.damaged(), receipt.getNumber());
        }
        receipts.save(receipt);
        boolean complete = o.getItems().stream().allMatch(i -> i.getReceivedQuantity().compareTo(i.getQuantity()) >= 0);
        // a delivery with nothing accepted does not move the order forward
        boolean anything = o.getItems().stream().anyMatch(i -> i.getReceivedQuantity().signum() > 0);
        if (complete) o.setStatus(OrderStatus.RECEIVED);
        else if (anything) o.setStatus(OrderStatus.PARTIALLY_RECEIVED);
        orders.flush();
        audit.record(actor, "GOODS_RECEIVED", "PurchaseOrder", id, receipt.getNumber());
        notifier.supplier(o.getSupplierId(), receipt.getNumber() + " recorded against " + o.getNumber(), "/orders/" + id);
        return toDetail(actor, o);
    }

    @Transactional(readOnly = true)
    public byte[] document(Actor actor, Long id) {
        Detail d = detail(actor, id);
        List<String> out = new ArrayList<>(List.of("PURCHASE ORDER " + d.summary().number(), "Supplier: " + d.supplierName(),
                "Status: " + d.summary().status(), "Expected: " + (d.summary().expectedDate() == null ? "-" : d.summary().expectedDate()), "",
                "%-14s %-30s %9s %12s %6s".formatted("SKU", "Description", "Qty", "Unit price", "Tax %"), "-".repeat(76)));
        d.items().forEach(i -> out.add("%-14.14s %-30.30s %9s %12s %6s".formatted(i.sku(), i.description(),
                i.quantity().toPlainString(), i.unitPrice().toPlainString(), i.taxRate().toPlainString())));
        out.addAll(List.of("-".repeat(76), "Subtotal: " + d.subtotal(), "Tax:      " + d.taxTotal(), "TOTAL:    " + d.summary().total()));
        return SimplePdf.render(out);
    }

    private Specification<PurchaseOrder> scope(Actor a) {
        if (AccessPolicy.seesAllDepartments(a)) return all();
        return switch (a.role()) {
            case SUPPLIER -> Specification.<PurchaseOrder>where(eq("supplierId", a.supplierId()))
                    .and((r, q, cb) -> cb.notEqual(r.get("status"), OrderStatus.DRAFT));
            case DEPARTMENT_MANAGER -> eq("departmentId", a.departmentId());
            default -> none();
        };
    }

    private boolean visible(Actor a, PurchaseOrder o) {
        return AccessPolicy.canViewOrder(a, o.getDepartmentId(), o.getSupplierId(), o.getStatus());
    }

    /** Receipt statuses are only ever set by recording goods, never chosen manually. */
    private List<OrderStatus> allowed(Actor a, PurchaseOrder o) {
        Set<OrderStatus> manual = switch (a.role()) {
            case ADMIN, PROCUREMENT_MANAGER -> Set.of(OrderStatus.ISSUED, OrderStatus.CANCELLED, OrderStatus.CLOSED);
            case SUPPLIER -> Set.of(OrderStatus.ACKNOWLEDGED);
            default -> Set.of();
        };
        return Arrays.stream(OrderStatus.values()).filter(s -> manual.contains(s) && o.getStatus().canBecome(s)).toList();
    }

    private Detail toDetail(Actor actor, PurchaseOrder o) {
        return new Detail(Summary.of(o), suppliers.findById(o.getSupplierId()).map(Supplier::getName).orElse(""),
                o.getSubtotal(), o.getTaxTotal(),
                o.getItems().stream().map(i -> new Item(i.getId(), i.getSku(), i.getDescription(), i.getQuantity(),
                        i.getUnitPrice(), i.getTaxRate(), i.getReceivedQuantity())).toList(),
                receipts.findByPurchaseOrderIdOrderById(o.getId()).stream().map(g -> new Receipt(g.getId(), g.getNumber(), g.getNote(),
                        g.getReceivedAt(), g.getLines().stream().map(l -> new ReceiptLine(l.getOrderItemId(), l.getAccepted(),
                        l.getDamaged(), l.getRejected(), l.getReason())).toList())).toList(),
                allowed(actor, o));
    }
}
