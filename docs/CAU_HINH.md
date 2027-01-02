# Việc chủ app cần cấu hình

Khi chưa làm các bước này, app vẫn chạy phần miễn phí. Màn hình PRO vẫn hiện bảng giá nhưng nút mua ghi "Chưa mở bán" và bản phát hành không có quảng cáo.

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
Đã điền trong `gradle.properties`: mã app và bốn đơn vị quảng cáo. Tài khoản AdMob vào bằng Gmail ngoquocchung01. Loại nào để trống mã thì loại đó tắt.

| Loại | Hiện khi nào |
|---|---|
| Có thưởng | Người dùng miễn phí bấm một kiểu PRO và tự chọn xem quảng cáo để dùng một lần, tối đa 10 lần một ngày |
| Toàn màn hình | Rời màn hình kết quả, trừ kết quả đầu tiên |
| Khi mở app | Từ lần mở thứ ba, và khi quay lại sau ít nhất 10 phút |
| Biểu ngữ | Cuối các tab Tạo, Công cụ, Lịch đăng |

Hai quảng cáo che màn hình cách nhau ít nhất 3 phút. Muốn chỉnh thì sửa `core/AdRules.kt`. Người dùng PRO không thấy quảng cáo.

Bản debug luôn dùng mã mẫu của Google. Bản dùng thử thường mở sẵn PRO nên không có quảng cáo; muốn xem quảng cáo thì lấy tệp `ai-kinh-doanh-ban-hang-xem-quang-cao` trong Actions. **Không tự bấm quảng cáo thật**, AdMob có thể khóa tài khoản.

Sau khi app phát hành công khai: vào AdMob, thêm cửa hàng cho app để được duyệt. Trước bước đó Google hạn chế lượng quảng cáo.

## 4. Google Play
Cần trang chính sách quyền riêng tư công khai (nội dung có trong app, mục Cá nhân), ảnh chụp màn hình, phần An toàn dữ liệu, khai báo có quảng cáo, và đợt thử nghiệm kín nếu tài khoản của bạn bị yêu cầu.

## 5. Gemini trong app
Mỗi người dùng tự dán API key Gemini của họ (mục Cá nhân, Khóa dùng AI). Chủ app không cần key, không tốn phí. **Không đưa key của bạn vào mã nguồn.**

Trước khi phát hành bản có Gemini: sửa trang chính sách quyền riêng tư trên web cho khớp mục "Gemini trong app" ở màn hình Quyền riêng tư, và khai lại phần An toàn dữ liệu trên Play Console (nội dung người dùng tự gửi tới Google).

Danh sách bản Gemini nằm ở `core/Gemini.kt`, mục `models`: chỉ gồm bản có lượt miễn phí, mới nhất đứng trước. Hết lượt thì app lùi xuống bản kế, hết lượt trong ngày thì hôm sau tự quay lại bản mới. Bản Flash mới Google ra sau này app tự thấy; dòng tên khác (như Helium) thì cần thêm vào danh sách.

### Trợ lý giọng nói
Nút Trợ lý ở giữa thanh dưới mở cuộc nói chuyện trực tiếp với Gemini Live, cũng bằng key của người dùng. Danh sách bản nằm ở `core/Live.kt`, mục `models`; Live 1 miễn phí 20 lượt mỗi ngày, hết thì lùi sang 4 Live. Lời dặn, màn hình và việc trợ lý được làm nằm ở `core/Guide.kt`: thêm màn hình mới thì thêm vào `places`. Trợ lý không tự chụp ảnh, gửi bài hay mua gói.

Trước khi phát hành: thêm mục trợ lý giọng nói vào trang quyền riêng tư trên web, và khai **dữ liệu âm thanh** gửi tới Google trong phần An toàn dữ liệu.

### Làm ảnh và video
App viết prompt rồi gửi kèm ảnh sang ChatGPT hoặc Gemini, hoặc chép prompt và mở Google Flow. Flow không có API chính thức nên người dùng tự dán và tải xuống trong Flow.
