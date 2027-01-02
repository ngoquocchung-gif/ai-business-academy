# Kiến trúc

Kotlin, Jetpack Compose, Material 3, MVVM, một module `app`. Không có máy chủ: mẫu prompt và dữ liệu người dùng nằm trên máy; chỉ gọi thẳng Gemini bằng key của người dùng khi họ bấm một kiểu.

| Thư mục | Việc |
|---|---|
| `noi-dung/canh.py` | Vẽ tranh nhỏ cho từng kiểu ở màn hình Tạo, ra `assets/content/scenes.json`. Thêm kiểu mới thì thêm một cảnh ở đây |
| `core/` | Logic thuần Kotlin, có kiểm thử: các kiểu ảnh, video, bài viết; ghép prompt; gọi Gemini; phân quyền |
| `data/` | Room (bài đã lưu, lịch, công cụ ghim), DataStore (hồ sơ, cài đặt), nội dung |
| `billing/` | Google Play Billing, giá lấy từ Google Play |
| `ads/` | AdMob, biểu ngữ, màn hình đồng ý. Lịch hiện ở `core/AdRules.kt` |
| `work/` | Nhắc lịch đăng bằng WorkManager |
| `ui/` | Giao diện |
| `assets/content/` | Ngành và hơn 2.000 mẫu prompt |

## Khóa PRO
1. Kiểu miễn phí ghi cố định trong `Functions` (`free = true`), kiểm tra ở `AccessPolicy.canRun`.
2. App hỏi Google Play Billing ngay trên máy xem tài khoản có thuê bao `pro` hoặc gói trọn đời `pro_tron_doi` không, mỗi lần mở app và khi bấm Khôi phục.
3. Có khóa giấy phép (`academy.playLicenseKey`) thì app kiểm tra thêm chữ ký của Google trên giao dịch.
4. Không hỏi được Google Play (mất mạng) thì lần xác nhận gần nhất còn giá trị 7 ngày; gói trọn đời không hết hạn.

Giới hạn đã chấp nhận: người rành kỹ thuật có thể bẻ khóa app hoặc lấy kho PRO ra khỏi APK, vì không có máy chủ xác minh.

Bản `debug` (APK dùng thử) và bản `thu` (máy ảo) mở sẵn PRO bằng `OPEN_PRO`. Bản `release` luôn khóa. Không đưa bản này lên Google Play.

## Thêm hoặc sửa nội dung
Sửa trong `noi-dung/`, chạy `python3 noi-dung/dung.py`, rồi phát hành bản cập nhật qua Google Play.
