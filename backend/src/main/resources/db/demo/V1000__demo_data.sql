-- Demo data. Loaded only with the "demo" profile. Password comes from the DEMO_PASSWORD env var.
CREATE EXTENSION IF NOT EXISTS pgcrypto;
INSERT INTO departments(id,code,name,annual_budget) VALUES
 (1,'IT','Information Technology',250000),(2,'OPS','Operations',180000),(3,'FIN','Finance',60000);
INSERT INTO suppliers(id,name,tax_id,email,phone,address,category,status) VALUES
 (1,'Northwind Office Supplies','NW-100200','sales@northwind.example','+1 555 0100','12 Harbor Rd','Office','APPROVED'),
 (2,'Contoso Hardware','CT-300400','orders@contoso.example','+1 555 0111','8 Foundry St','IT Hardware','APPROVED'),
 (3,'Fabrikam Logistics','FB-500600','hello@fabrikam.example',NULL,NULL,'Logistics','PENDING');
INSERT INTO users(id,email,full_name,password_hash,role,department_id,supplier_id)
SELECT v.id, v.email, v.name, crypt('${demoPassword}', gen_salt('bf', 10)), v.role, v.dept, v.sup
FROM (VALUES
 (1,'admin@procureflow.example','Ada Admin','ADMIN',NULL::bigint,NULL::bigint),
 (2,'procurement@procureflow.example','Priya Procurement','PROCUREMENT_MANAGER',NULL,NULL),
 (3,'manager.it@procureflow.example','Marcus Manager','DEPARTMENT_MANAGER',1,NULL),
 (4,'employee.it@procureflow.example','Elena Employee','EMPLOYEE',1,NULL),
 (5,'manager.ops@procureflow.example','Omar Operations','DEPARTMENT_MANAGER',2,NULL),
 (6,'supplier@contoso.example','Sam Supplier','SUPPLIER',NULL,2)
) AS v(id,email,name,role,dept,sup);
INSERT INTO supplier_contacts(supplier_id,name,email,position) VALUES (2,'Sam Supplier','supplier@contoso.example','Account Manager');
INSERT INTO supplier_events(supplier_id,event_type,status,rating,comment,actor_id) VALUES
 (2,'STATUS','APPROVED',NULL,'Verified documents',2),(2,'RATING',NULL,4,'Delivered on time',2);
INSERT INTO requisitions(id,number,title,department_id,requester_id,status,total,submitted_at) VALUES
 (1,'PR-000001','Developer laptops',1,4,'ORDERED',12000,now()),
 (2,'PR-000002','Network switches',1,4,'PENDING_APPROVAL',7500,now()),
 (3,'PR-000003','Warehouse labels',2,5,'DRAFT',300,NULL),
 (4,'PR-000004','Monitors',1,4,'APPROVED',2000,now());
INSERT INTO requisition_items(requisition_id,sku,description,quantity,estimated_unit_price) VALUES
 (1,'LAP-14','14 inch laptop',10,1200),(2,'SW-48','48 port switch',5,1500),(3,'LBL-A6','A6 labels (box)',20,15),(4,'MON-27','27 inch monitor',8,250);
INSERT INTO approval_steps(requisition_id,round,level,required_role,decision,approver_id,decided_at) VALUES
 (1,1,1,'DEPARTMENT_MANAGER','APPROVED',3,now()),(1,1,2,'PROCUREMENT_MANAGER','APPROVED',2,now()),
 (2,1,1,'DEPARTMENT_MANAGER','PENDING',NULL,NULL),(2,1,2,'PROCUREMENT_MANAGER','PENDING',NULL,NULL),
 (4,1,1,'DEPARTMENT_MANAGER','APPROVED',3,now());
INSERT INTO purchase_orders(id,number,requisition_id,supplier_id,department_id,status,subtotal,tax_total,total,created_by)
 VALUES (1,'PO-000001',1,2,1,'PARTIALLY_RECEIVED',12000,1200,13200,2);
INSERT INTO purchase_order_items(id,purchase_order_id,sku,description,quantity,unit_price,tax_rate,received_quantity)
 VALUES (1,1,'LAP-14','14 inch laptop',10,1200,10,6);
INSERT INTO goods_receipts(id,number,purchase_order_id,received_by,note) VALUES (1,'GR-000001',1,2,'First shipment');
INSERT INTO goods_receipt_lines(goods_receipt_id,order_item_id,accepted,damaged,rejected,reason) VALUES (1,1,6,1,0,'Cracked screen');
INSERT INTO inventory_items(id,sku,description,on_hand,damaged,reorder_level) VALUES (1,'LAP-14','14 inch laptop',6,1,2);
INSERT INTO stock_movements(inventory_item_id,movement_type,quantity,reference,actor_id) VALUES (1,'RECEIPT',6,'GR-000001',2),(1,'DAMAGED',1,'GR-000001',2);
INSERT INTO invoices(id,supplier_invoice_no,supplier_id,purchase_order_id,invoice_date,due_date,total,status,discrepancies)
 VALUES (1,'CT-9001',2,1,current_date,current_date+30,10560,'DISCREPANCY','LAP-14: invoiced quantity 8.00 exceeds accepted, uninvoiced quantity 6.00');
INSERT INTO invoice_lines(invoice_id,order_item_id,quantity,unit_price,tax_rate) VALUES (1,1,8,1200,10);
INSERT INTO invoice_receipts VALUES (1,1);
INSERT INTO notifications(user_id,message,link) VALUES (3,'PR-000002 is waiting for your approval','/requisitions/2'),(2,'Invoice CT-9001 has matching discrepancies','/invoices/1');
SELECT setval(pg_get_serial_sequence(t,'id'), 100) FROM unnest(ARRAY['departments','suppliers','users','requisitions','purchase_orders','purchase_order_items','goods_receipts','inventory_items','invoices']) AS t;
