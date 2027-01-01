# AI Kinh Doanh Bán Hàng

**Đây là app ứng dụng prompt để bán hàng, không phải app học.** App có hơn 2.000 prompt, mỗi prompt là một công cụ dùng ngay cho một việc bán hàng.

## App làm gì

1. Người bán chụp món hàng hoặc chọn ảnh có sẵn.
2. Bấm một kiểu (ảnh, video, bài viết) hoặc chọn một trong hơn 2.000 công cụ.
3. Gemini nhìn ảnh và sinh ra prompt riêng cho món hàng đó. Với bài viết, Gemini viết luôn kết quả trong app.
4. Gửi prompt sang ChatGPT hoặc Gemini để làm ảnh, sang Google Flow để làm video.

Gemini chạy bằng API key miễn phí của chính người dùng. Chưa nối key hoặc chưa có ảnh thì app vẫn đưa ra prompt dựng sẵn, đã điền tên món, giá và ưu điểm.

## Tải và tài liệu

- Tải APK dùng thử: tab **Actions**, mở lần build mới nhất, mục **Artifacts**. **APK này mở sẵn PRO để thử.** Bản AAB đưa lên Google Play vẫn khóa PRO.
- Kiến trúc và tiến độ: [docs/KIEN_TRUC.md](docs/KIEN_TRUC.md), [docs/TIEN_DO.md](docs/TIEN_DO.md)
- Cấu hình thanh toán, quảng cáo, khóa ký: [docs/CAU_HINH.md](docs/CAU_HINH.md)

## Nội dung

- Các kiểu ảnh, video, bài viết ở màn hình Tạo: `core/Functions.kt`.
- Hơn 2.000 công cụ: `noi-dung/mau/` và phần prompt trong `noi-dung/bai/`. Sửa xong chạy `python3 noi-dung/dung.py`.
- Bản app học trước đây không còn là bản chính, được giữ ở nhánh `sua-loi-ban-cu`.

Repo này công khai theo lựa chọn của chủ dự án, nên **ai cũng đọc được kho PRO tại đây**. Muốn giữ riêng thì chuyển repo sang riêng tư.
**Không đưa lên đây** khóa ký, mật khẩu hay khóa bí mật.
