-- Phễu 5 bài miễn phí tới màn hình PRO (số lần cài khác nhau, chỉ gồm người đã đồng ý gửi số liệu)
SELECT name, detail, COUNT(DISTINCT install_id) AS nguoi FROM event WHERE name IN ('app_open','onboarding_done','lesson_start','lesson_done','pro_view') GROUP BY name, detail ORDER BY name, detail;
-- Quay lại ngày 1, 7, 30
WITH f AS (SELECT install_id, MIN(day) d0 FROM event WHERE name='app_open' GROUP BY install_id), n AS (SELECT 1 k UNION SELECT 7 UNION SELECT 30)
SELECT n.k AS ngay, COUNT(DISTINCT f.install_id) AS du_ngay, COUNT(DISTINCT e.install_id) AS quay_lai FROM n JOIN f ON f.d0 + n.k <= CAST(unixepoch()/86400 AS INTEGER) LEFT JOIN event e ON e.install_id=f.install_id AND e.name='app_open' AND e.day=f.d0+n.k GROUP BY n.k;
-- Mua mới, gia hạn, hủy theo tháng
SELECT strftime('%Y-%m', at, 'unixepoch') AS thang, kind, COUNT(*) AS so_luong FROM subscription_event GROUP BY thang, kind ORDER BY thang DESC;
