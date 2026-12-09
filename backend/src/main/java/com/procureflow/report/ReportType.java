package com.procureflow.report;

/** Report queries. :dept is null for organisation-wide callers; dates are inclusive. */
public enum ReportType {
    SPEND_BY_DEPARTMENT("""
            select d.code as code, d.name as department, count(o.id) as orders, coalesce(sum(o.total), 0) as spend, d.annual_budget as budget
            from departments d
            left join purchase_orders o on o.department_id = d.id and o.status not in ('DRAFT','CANCELLED')
              and o.created_at >= :from and o.created_at < :to
            where (cast(:dept as bigint) is null or d.id = :dept)
            group by d.id order by spend desc, d.code
            """),
    SPEND_BY_MONTH("""
            select to_char(o.created_at, 'YYYY-MM') as month, count(*) as orders, sum(o.total) as spend
            from purchase_orders o
            where o.status not in ('DRAFT','CANCELLED') and o.created_at >= :from and o.created_at < :to
              and (cast(:dept as bigint) is null or o.department_id = :dept)
            group by 1 order by 1
            """),
    ORDER_STATUS("""
            select o.status as status, count(*) as orders, sum(o.total) as value
            from purchase_orders o
            where o.created_at >= :from and o.created_at < :to and (cast(:dept as bigint) is null or o.department_id = :dept)
            group by o.status order by o.status
            """),
    PENDING_APPROVALS("""
            select s.required_role as level_role, count(*) as requisitions, sum(r.total) as value
            from requisitions r
            join lateral (select a.required_role from approval_steps a where a.requisition_id = r.id and a.decision = 'PENDING'
                          order by a.round desc, a.level limit 1) s on true
            where r.status = 'PENDING_APPROVAL' and r.submitted_at >= :from and r.submitted_at < :to
              and (cast(:dept as bigint) is null or r.department_id = :dept)
            group by s.required_role order by s.required_role
            """),
    SUPPLIER_PERFORMANCE("""
            with po as (
              select o.supplier_id, count(*) as orders, sum(o.total) as spend
              from purchase_orders o
              where o.status not in ('DRAFT','CANCELLED') and o.created_at >= :from and o.created_at < :to
                and (cast(:dept as bigint) is null or o.department_id = :dept)
              group by o.supplier_id),
            quality as (
              select o.supplier_id, sum(l.accepted) as accepted, sum(l.damaged + l.rejected) as defective
              from goods_receipt_lines l
              join goods_receipts g on g.id = l.goods_receipt_id
              join purchase_orders o on o.id = g.purchase_order_id
              where g.received_at >= :from and g.received_at < :to
                and (cast(:dept as bigint) is null or o.department_id = :dept)
              group by o.supplier_id),
            rating as (select supplier_id, round(avg(rating), 2) as rating from supplier_events where event_type = 'RATING' group by supplier_id)
            select s.name as supplier, coalesce(po.orders, 0) as orders, coalesce(po.spend, 0) as spend,
                   round(100 * q.defective / nullif(q.accepted + q.defective, 0), 2) as defect_percent, rating.rating as average_rating
            from suppliers s
            left join po on po.supplier_id = s.id
            left join quality q on q.supplier_id = s.id
            left join rating on rating.supplier_id = s.id
            where s.status in ('APPROVED','SUSPENDED')
            order by spend desc, s.name
            """),
    INVENTORY("""
            select sku, description, on_hand, damaged, reorder_level, (on_hand <= reorder_level) as low_stock
            from inventory_items order by sku
            """);

    final String sql;

    ReportType(String sql) { this.sql = sql; }
}
