"""Chạy thử app trên máy ảo: chào mừng, học bài 1, các tab, khóa bài 6, giao diện tối. Dừng với lỗi nếu app văng."""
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
def link(id): adb('shell', 'am', 'start', '-W', '-a', 'android.intent.action.VIEW', '-d', f'aikinhdoanhbanhang://lesson/{id}', PKG); time.sleep(2.5); alive()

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

def pro():
    # Bản .thu mở sẵn PRO: đi hết các bước của vài bài để xem bằng mắt.
    tap('Tiếp tục', True)
    for _ in range(4): tap('Tiếp tục', True)
    tap('Vào học', True); time.sleep(2); shot('pro_trang_chu')
    for id in ('nm06', 'ha12', 'gf03'):
        link(id); shot(id + '_1'); tap('Bắt đầu', True); shot(id + '_2'); tap('Tiếp tục', True); shot(id + '_3'); tap('Tôi đã có kết quả', True); shot(id + '_4'); tap('Tiếp tục', True)
        # Câu hỏi: chọn phương án đầu tiên.
        o = [x for x in nodes() if 'EditText' not in x[2] and x[1][1] > 500 and len(x[0]) > 20 and x[1][3] < 2000]; adb('shell', 'input', 'tap', '500', str((o[0][1][1] + o[0][1][3]) // 2)); time.sleep(1); shot(id + '_5')
    adb('shell', 'am', 'force-stop', PKG); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(5); alive()
    tap('Học viện', True, 0); shot('pro_hoc_vien'); tap('Tạo video bằng Google Flow', True); shot('pro_khoa_flow'); adb('shell', 'input', 'keyevent', '4'); time.sleep(1); tap('Kho Prompt', True, 0); time.sleep(3); shot('pro_kho')
    # Đang xem mẫu PRO mà app bị tắt nền: quay lại vẫn phải thấy mẫu.
    type_in('combo'); tap('Tạo combo trên sàn có lãi', True); find('Sao chép prompt', True, 0); revive(); find('Sao chép prompt', True, 0); shot('pro_mau_con'); adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5); swipe(); shot('pro_kho_2'); tap('Cá nhân', True, 0); shot('pro_ca_nhan')
    print('ĐẠT PRO', n, 'ảnh')

adb('logcat', '-c', '-b', 'all')
adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(6); alive()
find('Bạn kinh doanh ngành nào?', scroll=0)
if os.environ.get('DUOI'): pro(); sys.exit()
shot('chao_mung')
tap('Mỹ phẩm', True)
tap('Tiếp tục', True)
# Xoay máy giữa lúc khai báo: ngành vừa chọn phải còn.
adb('shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0')
for v in ('1', '0'): adb('shell', 'settings', 'put', 'system', 'user_rotation', v); time.sleep(3); alive()
tap('Son dưỡng', True)
for _ in range(4): tap('Tiếp tục', True)
shot('lo_trinh'); tap('Vào học', True); find('5 bài miễn phí'); shot('trang_chu')
link('nm01'); find('Viết bài bán hàng Facebook', scroll=0); shot('bai1_mo_dau')
tap('Bắt đầu', True); tap('Tiếp tục', True); shot('bai1_bieu_mau'); tap('Tiếp tục', True); find('Son dưỡng', scroll=1); find('[điền giá bán]', scroll=0); shot('bai1_prompt')
adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5); find('Giá bán', scroll=0); tap('Tiếp tục', True)  # nút Quay lại của máy chỉ lùi một bước
tap('Sao chép prompt', True); tap('Mở công cụ AI', True); find('Claude', True, 0); find('Gemini', True, 0); shot('chon_cong_cu'); adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5); tap('Tôi đã có kết quả', True)
tap('Bôi kem xong mặt bóng', scroll=1); shot('bai1_chon'); tap('Tiếp tục', True); tap('Xóa đi, thay bằng', scroll=1); tap('Tiếp tục', True)
box = [x for x in nodes() if 'EditText' in x[2]][0][1]; adb('shell', 'input', 'tap', str(sum(box[::2]) // 2), str(sum(box[1::2]) // 2)); time.sleep(1)
adb('shell', 'input', 'text', 'Bai%sthu'); adb('shell', 'input', 'keyevent', '4'); time.sleep(1)
# Xoay máy rồi bị tắt nền: chữ đang gõ phải còn.
rotate(); find('Bai thu', scroll=1); revive(); find('Bai thu', scroll=1); shot('bai1_con_chu'); tap('Lưu và tiếp tục', True)
tap('Câu đầu nói đúng', scroll=1); shot('bai1_tu_cham'); tap('Hoàn thành bài 1', True); find('Xong bài 1!', scroll=0); shot('bai1_xong')
# Ôn bài đã xong: xoay máy hoặc bị tắt nền vẫn ở đúng bước.
link('nm01'); tap('Bắt đầu', True); tap('Tiếp tục', True); find('Giá bán', scroll=1); rotate(); find('Giá bán', scroll=1); revive(); find('Giá bán', scroll=1); shot('on_bai_dung_buoc')
for id, name, steps in (('nm02', 'so_sanh', 2), ('nm03', 'kich_ban', 1), ('nm04', 'tinh_huong', 1), ('nm05', 'ke_hoach', 1)):
    link(id); tap('Bắt đầu', True)
    for _ in range(steps - 1): tap('Tiếp tục', True)
    if id == 'nm05': tap('Đưa cả tuần vào Lịch đăng', True)
    shot(f'{id}_{name}')
link('nm06'); find('Bài này mở với PRO', scroll=0); shot('bai6_khoa')
assert not [x for x in nodes() if x[0] == 'Bắt đầu'], 'bài 6 bị mở'
tap('Xem gói PRO', True); find('Mở đủ 410 bài', scroll=0); find('199.000đ', scroll=0); find('1.990.000đ', scroll=0); shot('pro')
adb('shell', 'am', 'force-stop', PKG); adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(4); alive()
find('5 bài miễn phí')
for t, name in (('Học viện', 'hoc_vien'), ('Kho Prompt', 'kho_prompt'), ('Thực hành', 'thuc_hanh'), ('Cá nhân', 'ca_nhan')): tap(t, True, 0); shot(name)
tap('Thực hành', True, 0); tap('Bai thu', scroll=12); find('Kết quả đã lưu', scroll=0); revive(); find('Kết quả đã lưu', scroll=0); find('Bai thu', scroll=1); shot('nhat_ky_con'); adb('shell', 'input', 'keyevent', '4'); time.sleep(1.5); [swipe(False) for _ in range(12)]
tap('Tuần sau', True); shot('lich_tuan_sau'); [swipe(False) for _ in range(3)]
tap('Học viện', True, 0); tap('Kỹ thuật viết prompt', True); shot('khoa_hoc'); adb('shell', 'input', 'keyevent', '4'); time.sleep(1); tap('Cá nhân', True, 0)
tap('Phiên bản'); [tap('Phiên bản') for _ in range(4)]; find('Mã xét duyệt', True, 0); shot('ma_xet_duyet'); tap('OK', True, 0); find('Mã xét duyệt', True, 0); tap('Đóng', True, 0); [swipe(False) for _ in range(4)]
tap('Giao diện', True); tap('Giao diện', True, 0); shot('ca_nhan_toi'); tap('Trang chủ', True, 0); shot('trang_chu_toi')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.3'); time.sleep(4); alive(); shot('chu_to')
adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0')
print('ĐẠT', n, 'ảnh')
