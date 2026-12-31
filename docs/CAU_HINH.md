# Việc chủ app cần cấu hình

Khi chưa làm các bước này, app vẫn chạy 5 bài miễn phí. Phần PRO ghi "chưa mở bán" và bản phát hành không có quảng cáo.

## 1. Khóa ký (cần để có AAB)
`keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias academy`

GitHub > Settings > Secrets and variables > Actions, thêm: `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Giữ bản sao `release.jks` ở nơi an toàn.

## 2. Google Play Billing
Play Console > Kiếm tiền > Gói thuê bao: tạo sản phẩm mã `pro`, hai gói cơ bản tự gia hạn `pro-thang` (đề xuất 69.000đ) và `pro-nam` (đề xuất 399.000đ).

Tạo service account trên Google Cloud, bật Google Play Android Developer API, mời email đó vào Play Console với quyền xem đơn hàng và quản lý thuê bao.

## 3. Cloudflare
Kiểm tra hạn mức và giá hiện hành của Workers, R2, D1 trước khi làm; dịch vụ có thể phát sinh phí khi vượt hạn mức.

```
cd server && npm install
npx wrangler r2 bucket create ai-business-academy-content
npx wrangler d1 create ai-business-academy        # chép database_id vào wrangler.toml
npx wrangler d1 execute ai-business-academy --remote --file schema.sql
openssl ecparam -name prime256v1 -genkey -noout | openssl pkcs8 -topk8 -nocrypt -out grant.p8
openssl pkey -in grant.p8 -pubout -outform DER | base64 -w0      # khóa công khai cho app
npx wrangler secret put GRANT_PRIVATE_KEY < grant.p8
npx wrangler secret put GOOGLE_SA_EMAIL
npx wrangler secret put GOOGLE_SA_KEY
npx wrangler deploy
```
Điền `academy.apiBaseUrl` và `academy.grantPublicKey` vào `gradle.properties` (hai giá trị này không bí mật).

Hoàn tiền và gia hạn theo thời gian thực: tạo chủ đề Pub/Sub, đăng ký dạng push có xác thực tới `/v1/rtdn`, điền `RTDN_AUDIENCE`, `RTDN_EMAIL`. Báo cáo: `reports.sql`.

## 4. AdMob
Khi tài khoản được duyệt, điền `academy.admobAppId` và `academy.admobInterstitialId`. Bản debug luôn dùng mã thử nghiệm của Google. Tạo thông báo đồng ý trong AdMob > Quyền riêng tư và thông báo.

## 5. Google Play
Cần trang chính sách quyền riêng tư công khai (nội dung có trong app, mục Cá nhân), ảnh chụp màn hình, phần An toàn dữ liệu, khai báo có quảng cáo, và đợt thử nghiệm kín nếu tài khoản của bạn bị yêu cầu.
