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
    import base64
    b = base64.b64encode(adb('exec-out', 'screencap', '-p', raw=True)).decode(); t = f"{'b' if os.environ.get('DUOI') else 'a'}{n:02d}_{name}"
    for i in range(0, len(b), 6000): print('ANH', t, b[i:i+6000], flush=True)
    return
    open(f"{OUT}/{'b' if os.environ.get('DUOI') else 'a'}{n:02d}_{name}.png", 'wb').write(adb('exec-out', 'screencap', '-p', raw=True))
def alive():
    log = adb('logcat', '-d', '-b', 'crash')
    if PKG in log: shot('vang'); print(log[-5000:]); sys.exit('APP BỊ VĂNG')
def swipe(up=True): adb('shell', 'input', 'swipe', '500', '1500' if up else '700', '500', '700' if up else '1500', '400'); time.sleep(.7)
def find(text, exact=False, scroll=5):
    for i in range(scroll + 1):
        # Máy ảo chậm đôi khi báo một app khác không phản hồi; bấm Wait rồi thử tiếp.
        for _ in range(6):
            w = [x for x in nodes() if x[0] == 'Wait']
            if not w: break
            adb('shell', 'input', 'tap', str(sum(w[0][1][::2]) // 2), str(sum(w[0][1][1::2]) // 2)); time.sleep(8)
        hit = [x for x in nodes() if (x[0] == text if exact else text in x[0])]
        if hit: return hit[-1]
        if i < scroll: swipe()
    alive(); shot('khong_thay'); print([x[0] for x in nodes() if x[0]]); sys.exit(f'KHÔNG THẤY: {text}')
def tap(text, exact=False, scroll=5):
    b = find(text, exact, scroll)[1]
    adb('shell', 'input', 'tap', str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2)); time.sleep(1.2); alive()
def back(n=1):
    for _ in range(n): adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5)
def top(): [swipe(False) for _ in range(6)]
def start():
    tap('Mỹ phẩm', True); tap('Tiếp tục', True)
    # Xoay máy giữa lúc khai báo: ngành vừa chọn phải còn.
    adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0')
    for v in ('1', '0'): adb('shell', 'settings', 'put', 'system', 'user_rotation', v); time.sleep(3); alive()
    tap('Son dưỡng', True); tap('Tiếp tục', True); shot('khai_bao'); tap('Bắt đầu', True); find('Chụp món hàng của bạn'); shot('tao')

def pro():
    # Bản .thu mở sẵn PRO như APK dùng thử.
    start(); tap('Nắng sớm trên bàn gỗ', True); find('Gửi sang ChatGPT', True, 0); find('dùng đúng sản phẩm'); shot('pro_ket_qua_anh'); back()
    top(); tap('Có người mẫu', True); shot('pro_chon_kieu'); tap('Tùy chọn thêm', True); tap('9:16', True); tap('Dạo phố', True); find('Gửi sang ChatGPT', True, 0); find('tỷ lệ 9:16'); shot('pro_nguoi_mau'); back()
    top(); tap('Làm video', True); tap('Chỉ bàn tay', True); tap('10 giây', True); tap('Vuốt chất liệu', True); find('Chép và mở Google Flow', True, 0); find('dài 10 giây'); shot('pro_video'); back()
    top(); tap('Viết bài', True); tap('Khách chê đắt', True); find('Gửi sang ChatGPT', True, 0); shot('pro_viet_bai'); tap('Lưu lại', True); back()
    tap('Công cụ', True, 0); time.sleep(3); shot('pro_cong_cu')
    box = [x for x in nodes() if 'EditText' in x[2]][0][1]; adb('shell', 'input', 'tap', str(sum(box[::2]) // 2), str(sum(box[1::2]) // 2)); time.sleep(1)
    adb('shell', 'input', 'text', 'giao%shang%sbao%struoc'); back(); time.sleep(2); tap('Giao hàng trễ và cách báo trước', True); shot('pro_o_dien'); find('Lý do đã xác minh'); tap('Tạo câu lệnh', True, 0); find('Gửi sang ChatGPT', True, 0); shot('pro_cong_cu_xong'); back(2)
    tap('Lịch đăng', True, 0); shot('pro_lich'); find('Khách chê đắt'); tap('Cá nhân', True, 0); find('bản dùng thử mở sẵn PRO'); shot('pro_ca_nhan')
    print('ĐẠT PRO', n, 'ảnh')

adb('logcat', '-c', '-b', 'all')
adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(6); alive()
find('Bạn kinh doanh ngành nào?', scroll=0)
if os.environ.get('DUOI'): pro(); sys.exit()
shot('chao_mung'); start()
tap('Nền trắng đăng sàn', True); find('Gửi sang ChatGPT', True, 0); find('Nối Gemini', True); shot('ket_qua'); tap('Nối Gemini', True); find('Mở Google AI Studio', True); shot('noi_gemini')
# Sao chép một key giả, sang Google rồi quay lại: app phải tự nhận key và báo key không dùng được.
swipe(); box = [x for x in nodes() if 'EditText' in x[2]][-1][1]; adb('shell', 'input', 'tap', str(sum(box[::2]) // 2), str(sum(box[1::2]) // 2)); time.sleep(1)
adb('shell', 'input', 'text', 'AIza' + 'KeyGia123' * 4); adb('shell', 'input', 'keycombination', '113', '29'); adb('shell', 'input', 'keycombination', '113', '31'); time.sleep(1); back()
[swipe(False) for _ in range(3)]; tap('Mở Google AI Studio', True, 0); time.sleep(6); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(8); alive()
find('API key không dùng được', scroll=0); shot('tu_nhan_key'); back(2)
find('Quảng cáo nền màu', True); tap('Quảng cáo nền màu', True); find('Mở hết công cụ', scroll=0); find('199.000đ', scroll=0); find('1.990.000đ', scroll=0); shot('khoa_pro'); back()
adb('shell', 'am', 'force-stop', PKG); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(4); alive(); find('Chụp món hàng của bạn', scroll=0)
tap('Chọn từ máy', True, 0); time.sleep(3); alive(); shot('chon_anh'); back()
if not [x for x in nodes() if x[0] == 'Công cụ']: back()
tap('Công cụ', True, 0); shot('cong_cu'); tap('Trả lời khách chê đắt', True); shot('cong_cu_mo'); back()
tap('Lịch đăng', True, 0); tap('Tuần sau', True); shot('lich'); tap('Cá nhân', True, 0); shot('ca_nhan')
tap('Phiên bản'); [tap('Phiên bản') for _ in range(4)]; find('Mã xét duyệt', True, 0); tap('OK', True, 0); find('Mã xét duyệt', True, 0); tap('Đóng', True, 0); top()
tap('Giao diện', True); tap('Giao diện', True, 0); shot('ca_nhan_toi'); tap('Tạo', True, 0); shot('tao_toi')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.3'); time.sleep(4); alive(); shot('chu_to')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0')
print('ĐẠT', n, 'ảnh')
