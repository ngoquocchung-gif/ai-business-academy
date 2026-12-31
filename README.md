# AI Kinh Doanh Bán Hàng

App Android dạy người Việt dùng AI để kinh doanh: 5 bài miễn phí, 395 bài PRO, 2.000 mẫu prompt, bán gói tháng, năm và trọn đời qua Google Play.

- Tải APK dùng thử: tab **Actions**, mở lần build mới nhất, mục **Artifacts**.
- Kiến trúc và tiến độ: [docs/KIEN_TRUC.md](docs/KIEN_TRUC.md), [docs/TIEN_DO.md](docs/TIEN_DO.md)
- Cấu hình thanh toán, quảng cáo, khóa ký: [docs/CAU_HINH.md](docs/CAU_HINH.md)

## Nội dung

- `noi-dung/bai/`: bài PRO dạng chữ, mỗi khóa một tệp. `noi-dung/them/`: kết quả mẫu, lỗi hay gặp và bước thêm của từng bài. `noi-dung/mau/`: mẫu prompt.
- Sửa xong chạy `python3 noi-dung/dung.py`. Lệnh này kiểm tra đủ số lượng, bài trùng, đáp án, rồi ghi thẳng vào `app/src/main/assets/content/`.

Repo này công khai theo lựa chọn của chủ dự án, nên **ai cũng đọc được bài PRO tại đây**. Muốn giữ riêng thì chuyển repo sang riêng tư.
**Không đưa lên đây** khóa ký, mật khẩu hay khóa bí mật.
