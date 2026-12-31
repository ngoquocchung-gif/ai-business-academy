# Kiến trúc

Kotlin, Jetpack Compose, Material 3, MVVM, một module `app`. Máy chủ Cloudflare Workers trong `server/`.

| Thư mục | Việc |
|---|---|
| `core/` | Logic thuần Kotlin, có kiểm thử: ghép prompt, phân quyền, chuỗi ngày, kiểu dữ liệu bài học |
| `data/` | Room (tiến độ, nhật ký, lịch, yêu thích), DataStore (hồ sơ, cài đặt), nội dung, số liệu |
| `billing/` | Google Play Billing, giá lấy từ Google Play |
| `ads/` | AdMob và màn hình đồng ý |
| `work/` | Nhắc học bằng WorkManager |
| `ui/` | Giao diện |
| `assets/content/` | Ngành, danh mục, 5 bài miễn phí, mẫu prompt miễn phí |

## Khóa bài PRO
1. Mã 5 bài miễn phí ghi cố định trong `AccessPolicy`.
2. App gửi mã giao dịch lên `/v1/entitlement`. Máy chủ hỏi Google Play, rồi ký giấy quyền ECDSA có hạn tối đa 72 giờ, gắn với mã cài đặt.
3. App chỉ tin giấy có chữ ký đúng. Không có biến "đã mua" lưu trong máy.
4. Bài PRO không nằm trong APK. Máy chủ chỉ trả bài khi giấy hợp lệ. App lưu bài đã mã hóa bằng khóa Android Keystore.
5. Deep link `aibusinessacademy://lesson/{id}` vẫn đi qua bước kiểm tra này.

Mất mạng: bài PRO đã tải còn đọc được tới khi giấy quyền hết hạn (tối đa 72 giờ).

## Thêm nội dung không cần cập nhật app
Tải `catalog.json` (tăng `contentVersion`, điền `sha256` từng bài), `lessons/{id}.json`, `prompts.json` lên R2. App tự kiểm tra SHA-256, tải lại tối đa 3 lần. Định dạng bài giống `assets/content/lessons/nm01.json`.
