package com.procureflow.inventory;

import static com.procureflow.common.Queries.*;

import com.procureflow.activity.AuditService;
import com.procureflow.common.ApiException;
import com.procureflow.common.PageResponse;
import com.procureflow.domain.Actor;
import java.math.BigDecimal;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class InventoryService {
    private final InventoryItemRepository items;
    private final StockMovementRepository movements;
    private final AuditService audit;

    public record View(Long id, String sku, String description, BigDecimal onHand, BigDecimal damaged,
                       BigDecimal reorderLevel, boolean lowStock, long version) {
        static View of(InventoryItem i) {
            return new View(i.getId(), i.getSku(), i.getDescription(), i.getOnHand(), i.getDamaged(), i.getReorderLevel(),
                    i.getOnHand().compareTo(i.getReorderLevel()) <= 0, i.getVersion());
        }
    }

    public record Movement(Long id, String type, BigDecimal quantity, String reference, java.time.Instant at) {}

    @Transactional(readOnly = true)
    public PageResponse<View> list(String q, int page, int size, String sort) {
        return PageResponse.of(items.findAll(search(q, "sku", "description"),
                page(page, size, sort, Set.of("id", "sku", "onHand"))), View::of);
    }

    @Transactional(readOnly = true)
    public PageResponse<Movement> history(Long itemId, int page, int size) {
        return PageResponse.of(movements.findByInventoryItemId(itemId, page(page, size, null, Set.of())),
                m -> new Movement(m.getId(), m.getMovementType(), m.getQuantity(), m.getReference(), m.getCreatedAt()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void receive(Actor actor, String sku, String description, BigDecimal accepted, BigDecimal damaged, String reference) {
        if (accepted.signum() == 0 && damaged.signum() == 0) return; // rejected goods never enter the warehouse
        InventoryItem item = items.lockBySku(sku).orElseGet(() -> {
            InventoryItem i = new InventoryItem();
            i.setSku(sku);
            i.setDescription(description);
            return items.saveAndFlush(i);
        });
        item.setOnHand(item.getOnHand().add(accepted));
        item.setDamaged(item.getDamaged().add(damaged));
        if (accepted.signum() > 0) move(actor, item.getId(), "RECEIPT", accepted, reference);
        if (damaged.signum() > 0) move(actor, item.getId(), "DAMAGED", damaged, reference);
    }

    /** Manual stock issue (negative) or count adjustment (either sign). */
    @CacheEvict(cacheNames = "reports", allEntries = true)
    public View adjust(Actor actor, Long id, String type, BigDecimal quantity, String reference, long version) {
        InventoryItem item = items.findById(id).orElseThrow(() -> ApiException.notFound("Inventory item"));
        ApiException.checkVersion(version, item.getVersion());
        BigDecimal delta = type.equals("ISSUE") ? quantity.abs().negate() : quantity;
        BigDecimal result = item.getOnHand().add(delta);
        if (result.signum() < 0) throw ApiException.conflict("Stock cannot become negative");
        item.setOnHand(result);
        items.flush();
        move(actor, id, type, delta, reference);
        audit.record(actor, "STOCK_" + type, "InventoryItem", id, delta + " " + reference);
        return View.of(item);
    }

    private void move(Actor actor, Long itemId, String type, BigDecimal quantity, String reference) {
        StockMovement m = new StockMovement();
        m.setInventoryItemId(itemId);
        m.setMovementType(type);
        m.setQuantity(quantity);
        m.setReference(reference);
        m.setActorId(actor.userId());
        movements.save(m);
    }
}
