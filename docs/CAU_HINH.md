# Việc chủ app cần cấu hình

Khi chưa làm các bước này, app vẫn chạy 5 bài miễn phí. Màn hình PRO vẫn hiện bảng giá nhưng nút mua ghi "Chưa mở bán" và bản phát hành không có quảng cáo.

## 1. Khóa ký (cần để có AAB)
`keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias academy`

GitHub > Settings > Secrets and variables > Actions, thêm: `KEYSTORE_BASE64` (`base64 -w0 release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Giữ bản sao `release.jks` ở nơi an toàn.

## 2. Google Play Billing
Play Console > Kiếm tiền > Gói thuê bao: tạo sản phẩm mã `pro`, hai gói cơ bản tự gia hạn `pro-thang` (199.000đ) và `pro-nam` (999.000đ).

Play Console > Kiếm tiền > Sản phẩm mua một lần: tạo sản phẩm mã `pro_tron_doi` (1.990.000đ).

Đây là giá khách trả, đã gồm thuế. Kiểm tra lại giá hiển thị cho Việt Nam trong Play Console trước khi bật bán. App tự lấy giá từ Google Play, đổi giá không cần sửa app. Riêng bảng giá niêm yết hiện khi chưa kết nối được Google Play nằm ở `core/Plans.kt`, đổi giá thì sửa cả ở đó.

Nên làm thêm: Play Console > Kiếm tiền > Thiết lập kiếm tiền, chép khóa giấy phép (khóa công khai) vào `academy.playLicenseKey` trong `gradle.properties`. App sẽ từ chối giao dịch giả chữ ký.

Không cần máy chủ, Cloudflare hay service account.

## 3. AdMob
Khi tài khoản được duyệt, điền `academy.admobAppId` và `academy.admobInterstitialId`. Bản debug luôn dùng mã thử nghiệm của Google. Tạo thông báo đồng ý trong AdMob > Quyền riêng tư và thông báo.

## 4. Google Play
Cần trang chính sách quyền riêng tư công khai (nội dung có trong app, mục Cá nhân), ảnh chụp màn hình, phần An toàn dữ liệu, khai báo có quảng cáo, và đợt thử nghiệm kín nếu tài khoản của bạn bị yêu cầu.

## 5. Gemini trong app
Mỗi người dùng tự dán API key Gemini của họ (mục Cá nhân, Gemini trong app). Chủ app không cần key, không tốn phí. **Không đưa key của bạn vào mã nguồn.**

Trước khi phát hành bản có Gemini: sửa trang chính sách quyền riêng tư trên web cho khớp mục "Gemini trong app" ở màn hình Quyền riêng tư, và khai lại phần An toàn dữ liệu trên Play Console (nội dung người dùng tự gửi tới Google).

Danh sách bản Gemini nằm ở `core/Gemini.kt`, mục `models`: chỉ gồm bản có lượt miễn phí, mới nhất đứng trước. Hết lượt thì app lùi xuống bản kế, hết lượt trong ngày thì hôm sau tự quay lại bản mới. Bản Flash mới Google ra sau này app tự thấy; dòng tên khác (như Helium) thì cần thêm vào danh sách.

### Xưởng video (PRO)
Google Flow không có API chính thức, nên app không tự gửi prompt vào Flow hay tự tải video từ Flow được: app chép prompt, mở Flow, người dùng tải xuống trong Flow. Không dùng các dịch vụ API Flow không chính thức, vì chúng cần tài khoản Google của người dùng và có thể hỏng bất cứ lúc nào.

Nút "Tạo video ngay trong app" gọi Gemini Omni Flash (Interactions API) bằng key của người dùng, key phải bật thanh toán. Phần này viết theo tài liệu của Google, **chưa thử bằng key thật**. Thử một video 4 giây trước khi phát hành.
