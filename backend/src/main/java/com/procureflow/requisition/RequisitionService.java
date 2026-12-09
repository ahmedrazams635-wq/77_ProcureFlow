package com.procureflow.requisition;

import static com.procureflow.common.Queries.*;

import com.procureflow.activity.AuditService;
import com.procureflow.activity.Notifier;
import com.procureflow.common.ApiException;
import com.procureflow.common.PageResponse;
import com.procureflow.domain.*;
import com.procureflow.requisition.RequisitionDtos.*;
import com.procureflow.user.Department;
import com.procureflow.user.DepartmentRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class RequisitionService {
    private static final Set<RequisitionStatus> COMMITTED =
            Set.of(RequisitionStatus.PENDING_APPROVAL, RequisitionStatus.APPROVED, RequisitionStatus.ORDERED);

    private final RequisitionRepository requisitions;
    private final ApprovalStepRepository steps;
    private final DepartmentRepository departments;
    private final AuditService audit;
    private final Notifier notifier;

    @Transactional(readOnly = true)
    public PageResponse<Summary> list(Actor actor, String q, RequisitionStatus status, Long departmentId, int page, int size, String sort) {
        Specification<Requisition> spec = scope(actor).and(search(q, "number", "title"))
                .and(eq("status", status)).and(eq("departmentId", departmentId));
        return PageResponse.of(requisitions.findAll(spec, page(page, size, sort, Set.of("id", "number", "title", "total", "status"))), Summary::of);
    }

    /** Requisitions whose current approval step this caller is allowed to decide. */
    @Transactional(readOnly = true)
    public List<Summary> approvalQueue(Actor actor) {
        return requisitions.findByStatusOrderBySubmittedAt(RequisitionStatus.PENDING_APPROVAL).stream()
                .filter(r -> current(r.getId()) != null && decidable(actor, r, current(r.getId())))
                .map(Summary::of).toList();
    }

    @Transactional(readOnly = true)
    public Detail detail(Actor actor, Long id) {
        return toDetail(actor, requisitions.findById(id).filter(r -> visible(actor, r)).orElseThrow(() -> ApiException.notFound("Requisition")));
    }

    public Detail create(Actor actor, Save body) {
        if (actor.role() == Role.SUPPLIER) throw ApiException.forbidden("Suppliers cannot raise requisitions");
        Long dept = AccessPolicy.seesAllDepartments(actor) && body.departmentId() != null ? body.departmentId() : actor.departmentId();
        if (dept == null || !departments.existsById(dept)) throw ApiException.badRequest("A valid department is required");
        Requisition r = new Requisition();
        r.setNumber("PR-%06d".formatted(requisitions.nextNumber()));
        r.setDepartmentId(dept);
        r.setRequesterId(actor.userId());
        apply(r, body);
        requisitions.save(r);
        audit.record(actor, "REQUISITION_CREATED", "Requisition", r.getId(), r.getNumber());
        return toDetail(actor, r);
    }

    public Detail update(Actor actor, Long id, Save body) {
        Requisition r = owned(actor, id);
        ApiException.checkVersion(body.version(), r.getVersion());
        if (!r.getStatus().editable()) throw ApiException.conflict("Only draft or rejected requisitions can be edited");
        apply(r, body);
        r.setStatus(RequisitionStatus.DRAFT);
        requisitions.flush();
        audit.record(actor, "REQUISITION_UPDATED", "Requisition", id, "total " + r.getTotal());
        return toDetail(actor, r);
    }

    public Detail submit(Actor actor, Long id, long version) {
        Requisition r = owned(actor, id);
        ApiException.checkVersion(version, r.getVersion());
        if (!r.getStatus().editable()) throw ApiException.conflict("This requisition cannot be submitted");
        // the department row lock serialises submissions, so two requests cannot both spend the same budget
        Department d = departments.lockById(r.getDepartmentId()).orElseThrow(() -> ApiException.notFound("Department"));
        if (r.getTotal().compareTo(remaining(d)) > 0) throw ApiException.conflict("The department budget is not sufficient");
        int round = steps.findByRequisitionIdOrderByRoundAscLevelAsc(id).stream().mapToInt(ApprovalStep::getRound).max().orElse(0) + 1;
        List<Role> chain = ApprovalPolicy.chainFor(r.getTotal());
        for (int i = 0; i < chain.size(); i++) {
            ApprovalStep s = new ApprovalStep();
            s.setRequisitionId(id);
            s.setRound(round);
            s.setLevel(i + 1);
            s.setRequiredRole(chain.get(i));
            steps.save(s);
        }
        r.setStatus(RequisitionStatus.PENDING_APPROVAL);
        r.setSubmittedAt(Instant.now());
        requisitions.flush();
        audit.record(actor, "REQUISITION_SUBMITTED", "Requisition", id, "levels " + chain.size());
        notifier.role(chain.get(0), r.getDepartmentId(), r.getNumber() + " is waiting for your approval", "/requisitions/" + id);
        return toDetail(actor, r);
    }

    public Detail decide(Actor actor, Long id, Decision body) {
        Requisition r = requisitions.lockById(id).filter(x -> visible(actor, x)).orElseThrow(() -> ApiException.notFound("Requisition"));
        ApiException.checkVersion(body.version(), r.getVersion());
        if (r.getStatus() != RequisitionStatus.PENDING_APPROVAL) throw ApiException.conflict("Nothing is awaiting approval");
        ApprovalStep step = current(id);
        if (step == null || !decidable(actor, r, step)) throw ApiException.forbidden("You cannot decide the current approval level");
        if (!body.approve() && (body.comment() == null || body.comment().isBlank()))
            throw ApiException.badRequest("A comment is required when rejecting");
        step.setDecision(body.approve() ? "APPROVED" : "REJECTED");
        step.setApproverId(actor.userId());
        step.setComment(body.comment());
        step.setDecidedAt(Instant.now());
        steps.flush();
        String link = "/requisitions/" + id;
        ApprovalStep next = current(id);
        if (!body.approve()) {
            steps.findByRequisitionIdOrderByRoundAscLevelAsc(id).stream().filter(s -> s.getDecision().equals("PENDING"))
                    .forEach(s -> s.setDecision("SKIPPED"));
            r.setStatus(RequisitionStatus.REJECTED);
            notifier.user(r.getRequesterId(), r.getNumber() + " was rejected: " + body.comment(), link);
        } else if (next == null) {
            r.setStatus(RequisitionStatus.APPROVED);
            notifier.user(r.getRequesterId(), r.getNumber() + " was approved", link);
            notifier.role(Role.PROCUREMENT_MANAGER, null, r.getNumber() + " is ready for a purchase order", link);
        } else {
            notifier.role(next.getRequiredRole(), r.getDepartmentId(), r.getNumber() + " is waiting for your approval", link);
        }
        requisitions.flush();
        audit.record(actor, "REQUISITION_" + step.getDecision(), "Requisition", id, "level " + step.getLevel() + " " + body.comment());
        return toDetail(actor, r);
    }

    public Detail cancel(Actor actor, Long id, long version) {
        Requisition r = owned(actor, id);
        ApiException.checkVersion(version, r.getVersion());
        if (!r.getStatus().cancellable()) throw ApiException.conflict("This requisition cannot be cancelled");
        steps.findByRequisitionIdOrderByRoundAscLevelAsc(id).stream().filter(s -> s.getDecision().equals("PENDING"))
                .forEach(s -> s.setDecision("SKIPPED"));
        r.setStatus(RequisitionStatus.CANCELLED);
        requisitions.flush();
        audit.record(actor, "REQUISITION_CANCELLED", "Requisition", id, r.getNumber());
        return toDetail(actor, r);
    }

    private void apply(Requisition r, Save body) {
        r.setTitle(body.title().trim());
        r.setJustification(body.justification());
        r.setNeededBy(body.neededBy());
        r.getItems().clear();
        for (Item i : body.items()) {
            RequisitionItem item = new RequisitionItem();
            item.setSku(i.sku().toUpperCase(java.util.Locale.ROOT));
            item.setDescription(i.description().trim());
            item.setQuantity(i.quantity());
            item.setEstimatedUnitPrice(i.estimatedUnitPrice());
            r.getItems().add(item);
        }
        r.setTotal(Money.totals(body.items().stream()
                .map(i -> new Money.Line(i.quantity(), i.estimatedUnitPrice(), BigDecimal.ZERO)).toList()).total());
    }

    private Specification<Requisition> scope(Actor a) {
        if (AccessPolicy.seesAllDepartments(a)) return all();
        return switch (a.role()) {
            case DEPARTMENT_MANAGER -> eq("departmentId", a.departmentId());
            case EMPLOYEE -> eq("requesterId", a.userId());
            default -> none();
        };
    }

    private boolean visible(Actor a, Requisition r) {
        return AccessPolicy.canViewRequisition(a, r.getDepartmentId(), r.getRequesterId());
    }

    private Requisition owned(Actor actor, Long id) {
        Requisition r = requisitions.findById(id).filter(x -> visible(actor, x)).orElseThrow(() -> ApiException.notFound("Requisition"));
        if (!r.getRequesterId().equals(actor.userId()) && actor.role() != Role.ADMIN)
            throw ApiException.forbidden("Only the requester can change this requisition");
        return r;
    }

    private ApprovalStep current(Long requisitionId) {
        return steps.findFirstByRequisitionIdAndDecisionOrderByRoundDescLevelAsc(requisitionId, "PENDING").orElse(null);
    }

    private boolean decidable(Actor a, Requisition r, ApprovalStep s) {
        return ApprovalPolicy.canDecide(s.getRequiredRole(), a, r.getRequesterId(), r.getDepartmentId());
    }

    private BigDecimal remaining(Department d) {
        Instant yearStart = LocalDate.now(ZoneOffset.UTC).withDayOfYear(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return d.getAnnualBudget().subtract(requisitions.committed(d.getId(), COMMITTED, yearStart));
    }

    private Detail toDetail(Actor actor, Requisition r) {
        ApprovalStep step = r.getStatus() == RequisitionStatus.PENDING_APPROVAL ? current(r.getId()) : null;
        return new Detail(Summary.of(r), r.getJustification(),
                r.getItems().stream().map(i -> new Item(i.getSku(), i.getDescription(), i.getQuantity(), i.getEstimatedUnitPrice())).toList(),
                steps.findByRequisitionIdOrderByRoundAscLevelAsc(r.getId()).stream().map(s -> new Step(s.getRound(), s.getLevel(),
                        s.getRequiredRole(), s.getDecision(), s.getApproverId(), s.getComment(), s.getDecidedAt())).toList(),
                departments.findById(r.getDepartmentId()).map(this::remaining).orElse(BigDecimal.ZERO),
                step != null && decidable(actor, r, step));
    }
}
