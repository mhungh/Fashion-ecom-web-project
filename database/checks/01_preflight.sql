-- Read-only checks AFTER both baseline scripts; all counts should be 0.
SELECT 'orders_without_customer' AS check_name, count(*) AS issues
FROM orders o LEFT JOIN customers c ON c.user_id = o.customer_id
WHERE c.user_id IS NULL
UNION ALL
SELECT 'history_with_missing_staff', count(*)
FROM order_status_history h LEFT JOIN staff s ON s.user_id = h.changed_by_staff_id
WHERE h.changed_by_staff_id IS NOT NULL AND s.user_id IS NULL
UNION ALL
SELECT 'ambiguous_or_untyped_users', count(*)
FROM users u LEFT JOIN customers c ON c.user_id = u.id
LEFT JOIN staff s ON s.user_id = u.id
WHERE (c.user_id IS NULL) = (s.user_id IS NULL)
UNION ALL
SELECT 'non_normalized_email', count(*)
FROM users WHERE email <> lower(btrim(email))
UNION ALL
SELECT 'case_insensitive_duplicate_email_groups', count(*)
FROM (SELECT lower(btrim(email)) FROM users GROUP BY lower(btrim(email)) HAVING count(*) > 1) duplicates;
