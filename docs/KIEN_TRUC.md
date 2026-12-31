# Kiến trúc

Kotlin, Jetpack Compose, Material 3, MVVM, một module `app`. Không có máy chủ: toàn bộ bài học, mẫu prompt và dữ liệu người dùng nằm trên máy.

| Thư mục | Việc |
|---|---|
| `core/` | Logic thuần Kotlin, có kiểm thử: ghép prompt, phân quyền, chuỗi ngày, kiểu dữ liệu bài học |
| `data/` | Room (tiến độ, nhật ký, lịch, yêu thích), DataStore (hồ sơ, cài đặt), nội dung |
| `billing/` | Google Play Billing, giá lấy từ Google Play |
| `ads/` | AdMob và màn hình đồng ý |
| `work/` | Nhắc học bằng WorkManager |
| `ui/` | Giao diện |
| `assets/content/` | Ngành, danh mục, 400 bài học, 2.000 mẫu prompt |

## Khóa bài PRO
1. Mã 5 bài miễn phí ghi cố định trong `AccessPolicy`.
2. App hỏi Google Play Billing ngay trên máy xem tài khoản có thuê bao `pro` hoặc gói trọn đời `pro_tron_doi` không, mỗi lần mở app và khi bấm Khôi phục.
3. Có khóa giấy phép (`academy.playLicenseKey`) thì app kiểm tra thêm chữ ký của Google trên giao dịch.
4. Không hỏi được Google Play (mất mạng) thì lần xác nhận gần nhất còn giá trị 7 ngày; gói trọn đời không hết hạn.
5. Deep link `aikinhdoanhbanhang://lesson/{id}` vẫn đi qua bước kiểm tra này.

Giới hạn đã chấp nhận: người rành kỹ thuật có thể bẻ khóa app hoặc lấy bài PRO ra khỏi APK, vì không có máy chủ xác minh.

Bản dựng `thu` mở sẵn PRO, chỉ dùng trên máy ảo để chụp màn hình. Không đưa bản này lên Google Play.

## Thêm hoặc sửa nội dung
Sửa trong `noi-dung/`, chạy `python3 noi-dung/dung.py`, rồi phát hành bản cập nhật qua Google Play.
