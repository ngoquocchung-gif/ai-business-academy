# Việc chủ app cần cấu hình

Khi chưa làm các bước này, app vẫn chạy 5 bài miễn phí. Màn hình PRO ghi "Chưa lấy được gói từ Google Play" và bản phát hành không có quảng cáo.

## 1. Khóa ký (cần để có AAB)
`keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias academy`

GitHub > Settings > Secrets and variables > Actions, thêm: `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Giữ bản sao `release.jks` ở nơi an toàn.

## 2. Google Play Billing
Play Console > Kiếm tiền > Gói thuê bao: tạo sản phẩm mã `pro`, hai gói cơ bản tự gia hạn `pro-thang` (đề xuất 69.000đ) và `pro-nam` (đề xuất 399.000đ).

Nên làm thêm: Play Console > Kiếm tiền > Thiết lập kiếm tiền, chép khóa giấy phép (khóa công khai) vào `academy.playLicenseKey` trong `gradle.properties`. App sẽ từ chối giao dịch giả chữ ký.

Không cần máy chủ, Cloudflare hay service account.

## 3. AdMob
Khi tài khoản được duyệt, điền `academy.admobAppId` và `academy.admobInterstitialId`. Bản debug luôn dùng mã thử nghiệm của Google. Tạo thông báo đồng ý trong AdMob > Quyền riêng tư và thông báo.

## 4. Google Play
Cần trang chính sách quyền riêng tư công khai (nội dung có trong app, mục Cá nhân), ảnh chụp màn hình, phần An toàn dữ liệu, khai báo có quảng cáo, và đợt thử nghiệm kín nếu tài khoản của bạn bị yêu cầu.
