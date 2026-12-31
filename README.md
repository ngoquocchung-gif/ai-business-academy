# AI Kinh Doanh Bán Hàng

App Android tiện ích cho người bán hàng: chụp món hàng, bấm một kiểu, ra kết quả. Gemini nhìn ảnh rồi viết bài ngay trong app, hoặc viết prompt để gửi sang ChatGPT, Gemini (làm ảnh), Google Flow (làm video).

- Tải APK dùng thử: tab **Actions**, mở lần build mới nhất, mục **Artifacts**. **APK này mở sẵn PRO để thử.** Bản AAB đưa lên Google Play vẫn khóa PRO.
- Kiến trúc và tiến độ: [docs/KIEN_TRUC.md](docs/KIEN_TRUC.md), [docs/TIEN_DO.md](docs/TIEN_DO.md)
- Cấu hình thanh toán, quảng cáo, khóa ký: [docs/CAU_HINH.md](docs/CAU_HINH.md)

## Nội dung

- Các kiểu ảnh, video, bài viết ở màn hình Tạo: `core/Functions.kt`.
- Hơn 2.000 công cụ: `noi-dung/mau/` và phần prompt trong `noi-dung/bai/`. Sửa xong chạy `python3 noi-dung/dung.py`.
- Phần bài học cũ không còn trong app; chữ của bài vẫn nằm ở `noi-dung/bai/` và lịch sử git.

Repo này công khai theo lựa chọn của chủ dự án, nên **ai cũng đọc được kho PRO tại đây**. Muốn giữ riêng thì chuyển repo sang riêng tư.
**Không đưa lên đây** khóa ký, mật khẩu hay khóa bí mật.
