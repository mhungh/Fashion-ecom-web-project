-- Read-only. Run after V007; every count must be zero before V008.
SELECT 'missing_payment' AS issue, count(*) FROM order_payments op LEFT JOIN payments p ON p.id=op.payment_id WHERE p.id IS NULL
UNION ALL SELECT 'missing_coupon', count(*) FROM order_coupons oc LEFT JOIN coupons c ON c.id=oc.coupon_id WHERE c.id IS NULL
UNION ALL SELECT 'inconsistent_primary_payment', count(*) FROM orders o
WHERE o.payment_id IS NOT NULL AND NOT EXISTS
(SELECT 1 FROM order_payments op WHERE op.payment_id=o.payment_id AND op.order_id=o.id);
