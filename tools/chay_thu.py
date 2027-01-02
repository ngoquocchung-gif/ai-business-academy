"""Chạy thử app trên máy ảo: khai báo, bấm từng kiểu ra kết quả, công cụ, lịch, khóa PRO, giao diện tối. Dừng với lỗi nếu app văng."""
import os, re, subprocess, sys, time, xml.etree.ElementTree as ET
BASE = 'com.ngoquocchung.aikinhdoanhbanhang'; PKG = BASE + os.environ.get('DUOI', '')
OUT = 'anh'; os.makedirs(OUT, exist_ok=True); n = 0

def adb(*a, raw=False):
    r = subprocess.run(['adb', *a], capture_output=True, timeout=90)
    return r.stdout if raw else r.stdout.decode('utf-8', 'replace')
def nodes():
    for _ in range(6):
        adb('shell', 'uiautomator', 'dump', '/sdcard/u.xml'); t = adb('exec-out', 'cat', '/sdcard/u.xml')
        try: root = ET.fromstring(t[t.index('<?xml'):])
        except Exception: time.sleep(1); continue
        out = []
        for e in root.iter('node'):
            b = list(map(int, re.findall(r'-?\d+', e.get('bounds'))))
            if b[2] > b[0] and b[3] > b[1]: out.append((e.get('text') or e.get('content-desc') or '', b, e.get('class'), e.get('enabled') == 'true'))
        return out
    return []
def shot(name):
    global n; n += 1; time.sleep(.8)
    open(f"{OUT}/{'b' if os.environ.get('DUOI') else 'a'}{n:02d}_{name}.png", 'wb').write(adb('exec-out', 'screencap', '-p', raw=True))
def alive():
    log = adb('logcat', '-d', '-b', 'crash')
    # Hộp báo treo bị tắt để app khác không che màn hình, nên app mình mà treo thì phải tự soi nhật ký.
    if f'ANR in {PKG}' in adb('logcat', '-d', '-b', 'system', '-s', 'ActivityManager'): shot('treo'); sys.exit('APP BỊ TREO')
    if PKG in log: shot('vang'); print(log[-5000:]); sys.exit('APP BỊ VĂNG')
def swipe(up=True): adb('shell', 'input', 'swipe', '500', '1500' if up else '700', '500', '700' if up else '1500', '400'); time.sleep(.7)
def find(text, exact=False, scroll=9):
    for i in range(scroll + 1):
        # Máy ảo chậm đôi khi báo một app khác không phản hồi; bấm Wait rồi thử tiếp.
        for _ in range(6):
            ns = nodes(); w = [x for x in ns if x[0] == 'Wait']
            if not w: break
            # Trình khởi chạy của máy ảo bị treo thì đóng nó đi, chờ cũng không hết.
            if any('Launcher' in x[0] for x in ns): w = [x for x in ns if x[0] == 'Close app'] or w
            adb('shell', 'input', 'tap', str(sum(w[0][1][::2]) // 2), str(sum(w[0][1][1::2]) // 2)); time.sleep(8)
        hit = [x for x in nodes() if (x[0] == text if exact else text in x[0])]
        if hit: return hit[-1]
        if i < scroll: swipe()
    alive(); shot('khong_thay'); print([x[0] for x in nodes() if x[0]]); sys.exit(f'KHÔNG THẤY: {text}')
def tap(text, exact=False, scroll=9):
    b = find(text, exact, scroll)[1]
    adb('shell', 'input', 'tap', str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2)); time.sleep(1.2); alive()
def back(n=1):
    for _ in range(n): adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5)
def top(): [swipe(False) for _ in range(9)]
def start():
    tap('Mỹ phẩm', True); tap('Tiếp tục', True)
    # Xoay máy giữa lúc khai báo: ngành vừa chọn phải còn.
    adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0')
    for v in ('1', '0'): adb('shell', 'settings', 'put', 'system', 'user_rotation', v); time.sleep(3); alive()
    tap('Son dưỡng', True); find('Giá bán cho khách', True); shot('khai_bao_giai_thich'); tap('Tiếp tục', True); shot('khai_bao'); tap('Bắt đầu', True); find('Chụp món hàng của bạn'); shot('tao'); swipe(); shot('tao_to_mau'); top()

def rotate():
    adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0')
    for v in ('1', '0'): adb('shell', 'settings', 'put', 'system', 'user_rotation', v); time.sleep(3); alive()
def kill():
    """Giả lập Android tắt app đang chạy nền."""
    for _ in range(8):
        time.sleep(2); adb('shell', 'am', 'kill', PKG)
        if not adb('shell', 'pidof', PKG).strip(): return
    sys.exit('KHÔNG TẮT NỀN ĐƯỢC')
def revive():
    adb('shell', 'input', 'keyevent', '3'); kill()
    adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(5); alive()
def type_in(text):
    box = [x for x in nodes() if 'EditText' in x[2]][0][1]; adb('shell', 'input', 'tap', str(sum(box[::2]) // 2), str(sum(box[1::2]) // 2)); time.sleep(1)
    adb('shell', 'input', 'text', text); adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5)

def cho(text, giay=40):
    for _ in range(giay // 2):
        if [x for x in nodes() if text in x[0]]: return
        time.sleep(2)
    alive(); shot('khong_thay'); print([x[0] for x in nodes() if x[0]]); print(open('may_chu_gia.log').read()); sys.exit(f'CHỜ KHÔNG THẤY: {text}')
def tro_ly():
    """Trợ lý giọng nói với máy chủ Gemini giả: Live 1 hết lượt thì lùi bản, nghe micro, nói, tự mở công cụ."""
    may = subprocess.Popen([sys.executable, 'tools/may_chu_gia.py'], stdout=open('may_chu_gia.log', 'w'), stderr=subprocess.STDOUT); time.sleep(2)
    try:
        # Chép sẵn một khóa, bấm nút lấy khóa ở màn hình Tạo: sang thẳng trang Google, quay lại là app tự nhận.
        tap('Cá nhân', True, 0); tap('Khóa dùng AI', True); [swipe() for _ in range(2)]
        box = [x for x in nodes() if 'EditText' in x[2]][-1][1]; adb('shell', 'input', 'tap', str(sum(box[::2]) // 2), str(sum(box[1::2]) // 2)); time.sleep(1)
        adb('shell', 'input', 'text', 'AIza' + 'KeyGia123' * 4); adb('shell', 'input', 'keycombination', '113', '29'); adb('shell', 'input', 'keycombination', '113', '31'); time.sleep(1); back(2)
        tap('Tạo', True, 0); top(); find('Lấy khóa để dùng AI', True); shot('nut_lay_khoa'); tap('Lấy khóa để dùng AI', True, 0); time.sleep(5)
        if [x for x in nodes() if x[0] == 'Khóa dùng AI']: sys.exit('CÒN DỪNG Ở TRANG HƯỚNG DẪN')
        adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(8); alive(); find('Trợ lý', True, 0)
        if [x for x in nodes() if x[0] == 'Lấy khóa để dùng AI']: shot('khong_nhan_khoa'); sys.exit('APP KHÔNG TỰ NHẬN KHÓA')
        shot('da_nhan_khoa'); tap('Trợ lý', True, 0); find('bằng key của bạn', scroll=0); shot('tro_ly_hoi_quyen'); tap('Đồng ý, bật micro', True, 0); time.sleep(2)
        b = [x for x in nodes() if x[0].upper() == 'WHILE USING THE APP'][0][1]; adb('shell', 'input', 'tap', str(sum(b[::2]) // 2), str(sum(b[1::2]) // 2))
        cho('Chào anh chị'); shot('tro_ly_chao')
        # Máy chủ giả nghe đủ tiếng từ micro thì nhờ app tìm và mở một công cụ.
        cho('Đã mở công cụ'); find('Bạn sẽ nhận được', True, 0); shot('tro_ly_mo_cong_cu')
        tap('Tắt micro', True, 0); find('Bật micro', True, 0); tap('Bật micro', True, 0)
        # Người dùng tự chuyển màn hình thì trợ lý được báo.
        back(); tap('Lịch đăng', True, 0); cho('Em thấy màn hình Lịch đăng'); shot('tro_ly_lich')
        # Gemini còn đang viết thì trợ lý phải nói đang viết, viết xong mới nói xong.
        tap('Tạo', True, 0); top(); tap('Làm ảnh', True); tap('Chỉ sản phẩm', True); tap('Nắng sớm trên bàn gỗ', True); cho('Đang viết, anh chị chờ chút'); find('Đang phân tích ảnh', scroll=0); shot('tro_ly_dang_viet')
        cho('Viết xong rồi', 60); find('Prompt viết từ ảnh', True); shot('tro_ly_viet_xong'); back()
        adb('shell', 'input', 'keyevent', '3'); time.sleep(3); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(4); alive(); find('Tắt trợ lý', True, 0)
        rotate(); find('Tắt trợ lý', True, 0)
        tap('Tắt trợ lý', True, 0); time.sleep(1); back(); find('Trợ lý', True, 0)
        if [x for x in nodes() if x[0] == 'Tắt trợ lý']: sys.exit('TRỢ LÝ KHÔNG TẮT')
        log = open('may_chu_gia.log').read(); print(log)
        for can in ('HẾT LƯỢT gemini-live-1', 'NỐI gemini-4-live', 'NGHE ĐỦ', 'KẾT QUẢ tim_cong_cu', 'KẾT QUẢ mo_cong_cu'):
            if can not in log: sys.exit(f'MÁY CHỦ GIẢ THIẾU: {can}')
    finally: may.terminate()

def pro():
    # Bản .thu mở sẵn PRO như APK dùng thử.
    start()
    # Chụp ảnh, app bị tắt nền lúc đang mở máy ảnh: chụp xong ảnh vẫn phải vào app.
    tap('Chụp ảnh', True, 0); time.sleep(6)
    for _ in range(6):
        hit = [x for x in nodes() if x[0].upper() in ('WHILE USING THE APP', 'NEXT', 'GOT IT', 'ALLOW', 'NO THANKS')]
        if not hit: break
        b = hit[0][1]; adb('shell', 'input', 'tap', str(sum(b[::2]) // 2), str(sum(b[1::2]) // 2)); time.sleep(3)
    kill(); shot('may_anh'); adb('shell', 'input', 'keyevent', '27'); time.sleep(6); shot('may_anh_chup')
    tap('Done', True, 0); time.sleep(6); alive(); find('Ảnh món hàng đã chọn', True, 0); shot('anh_con')
    tap('Làm ảnh', True); find('Ảnh đang dùng', True, 0); tap('Nắng sớm trên bàn gỗ', True); find('Ảnh món hàng', True, 0); revive(); find('Ảnh món hàng', True, 0); find('Gửi sang ChatGPT', True, 0); find('dùng đúng sản phẩm'); shot('ket_qua_con'); back()
    top(); find('Ảnh đang dùng', True, 0); shot('chon_kieu_anh')
    tap('Nắng sớm trên bàn gỗ', True); find('Gửi sang ChatGPT', True, 0); find('dùng đúng sản phẩm'); shot('pro_ket_qua_anh'); back()
    top(); tap('Có người mẫu', True); shot('pro_chon_kieu'); tap('Tùy chọn thêm', True); tap('9:16', True); find('Dạo phố', True); shot('tao_nguoi_mau'); tap('Dạo phố', True); find('Gửi sang ChatGPT', True, 0); find('tỷ lệ 9:16'); shot('pro_nguoi_mau'); back(2)
    top(); tap('Làm video', True); tap('Chỉ bàn tay', True); tap('Tùy chọn thêm', True); tap('10 giây', True); find('Vuốt chất liệu', True); shot('tao_video'); tap('Vuốt chất liệu', True); find('Chép và mở Google Flow', True, 0); find('dài 10 giây'); shot('pro_video'); back(2)
    top(); tap('Viết bài', True); find('Khách chê đắt', True); shot('tao_bai'); tap('Khách chê đắt', True); find('Gửi sang ChatGPT', True, 0); shot('pro_viet_bai'); find('Món này có gì hay?', True); tap('có số công bố sản phẩm', True); shot('dien_not'); tap('Điền vào câu lệnh', True); top(); find('có số công bố sản phẩm'); shot('da_dien'); find('Lưu lại', True); tap('Lưu lại', True); back(2)
    # Khu quay và live: đi theo bước, mở đúng việc.
    top(); tap('Quay và live', True); find('Viết kịch bản', True); shot('quay_video'); tap('Live bán hàng', True); shot('quay_live'); tap('Gặp chuyện khó', True); tap('Hết hàng giữa buổi live', True); find('Bạn sẽ nhận được', True, 0); back()
    tap('Xem tất cả việc quay và live', True); find('Hay dùng', True, 0); shot('quay_tat_ca'); back(2); find('Công cụ', True, 0)
    tap('Công cụ', True, 0); time.sleep(3); shot('pro_cong_cu')
    for nhom, viec in (('Trả lời khách', 'Khách nghi lừa đảo'), ('Giá bán, lời lỗ', 'Mức giảm giá tối đa'), ('Quản lý shop', 'Hàng dễ vỡ lên đường')):
        tap(nhom, True); find('Hay dùng', True, 0); find(viec, True); shot('pro_nhom'); back(); top()
    tap('Làm ảnh', True); tap('Tất cả', True, 0); find('Đổi phông nền ảnh sản phẩm', True); shot('pro_nhom_tat_ca'); back(); top()
    box = [x for x in nodes() if 'EditText' in x[2]][0][1]; adb('shell', 'input', 'tap', str(sum(box[::2]) // 2), str(sum(box[1::2]) // 2)); time.sleep(1)
    adb('shell', 'input', 'text', 'giao%shang%sbao%struoc'); back(); time.sleep(2); tap('Giao hàng trễ và cách báo trước', True); shot('pro_o_dien'); find('Lý do đã xác minh'); tap('Tạo câu lệnh', True, 0); find('Gửi sang ChatGPT', True, 0); shot('pro_cong_cu_xong'); back(2)
    tap('Lịch đăng', True, 0); shot('pro_lich'); tap('Khách chê đắt', scroll=12); find('Bài đã lưu', scroll=0); tap('Đọc khi quay', True); find('Chạy chữ', True, 0); tap('Chạy chữ', True, 0); time.sleep(3); shot('may_nhac_chu'); find('Dừng', True, 0); back(); revive(); find('Bài đã lưu', scroll=0); find('Khách chê đắt', scroll=0); shot('pro_bai_con'); back(); tap('Cá nhân', True, 0); find('bản dùng thử mở sẵn PRO'); shot('pro_ca_nhan')
    tro_ly()
    print('ĐẠT PRO', n, 'ảnh')

adb('logcat', '-c', '-b', 'all')
adb('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1')
adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(6); alive()
find('Bạn kinh doanh ngành nào?', scroll=0)
if os.environ.get('DUOI'): pro(); sys.exit()
shot('chao_mung'); start()
tap('Nền trắng đăng sàn', True); find('Gửi sang ChatGPT', True, 0); find('Lấy khóa để dùng AI', True); shot('ket_qua'); back(); tap('Cá nhân', True, 0); tap('Khóa dùng AI', True); find('Lấy khóa để dùng AI', True); shot('noi_gemini')
# Sao chép một key giả, sang Google rồi quay lại: app phải tự nhận key và báo key không dùng được.
swipe(); box = [x for x in nodes() if 'EditText' in x[2]][-1][1]; adb('shell', 'input', 'tap', str(sum(box[::2]) // 2), str(sum(box[1::2]) // 2)); time.sleep(1)
adb('shell', 'input', 'text', 'AIza' + 'KeyGia123' * 4); adb('shell', 'input', 'keycombination', '113', '29'); adb('shell', 'input', 'keycombination', '113', '31'); time.sleep(1); back()
[swipe(False) for _ in range(3)]; tap('Lấy khóa để dùng AI', True, 0); time.sleep(6); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(8); alive()
find('API key không dùng được', scroll=0); shot('tu_nhan_key'); back(); tap('Tạo', True, 0); top(); tap('Làm ảnh', True)
find('Quảng cáo nền màu', True); tap('Quảng cáo nền màu', True); find('Xem quảng cáo, dùng 1 lần', scroll=0); tap('Mở PRO, không quảng cáo', True, 0); find('Mở hết công cụ', scroll=0); find('199.000đ', scroll=0); find('1.990.000đ', scroll=0); shot('khoa_pro'); back(2)
adb('shell', 'am', 'force-stop', PKG); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(4); alive(); find('Chụp món hàng của bạn', scroll=0)
tap('Chọn từ máy', True, 0); time.sleep(3); alive(); shot('chon_anh'); back()
if not [x for x in nodes() if x[0] == 'Công cụ']: back()
tap('Công cụ', True, 0); find('Bạn đang cần gì?', scroll=0); shot('cong_cu'); tap('Trả lời khách', True); shot('nhom_khach'); find('Câu trả lời khi khách chê đắt', scroll=0); tap('Trả lời khách chê đắt', True); find('Bạn sẽ nhận được', scroll=0); find('Ví dụ kết quả', scroll=0); shot('cong_cu_mo'); back(2); find('Bạn đang cần gì?', scroll=0)
tap('Lịch đăng', True, 0); tap('Tuần sau', True); shot('lich'); tap('Cá nhân', True, 0); shot('ca_nhan')
tap('Phiên bản'); [tap('Phiên bản') for _ in range(4)]; find('Mã xét duyệt', True, 0); tap('OK', True, 0); find('Mã xét duyệt', True, 0); tap('Đóng', True, 0); top()
tap('Giao diện', True); tap('Giao diện', True, 0); shot('ca_nhan_toi'); tap('Tạo', True, 0); shot('tao_toi')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.3'); time.sleep(4); alive(); shot('chu_to')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0')
print('ĐẠT', n, 'ảnh')
