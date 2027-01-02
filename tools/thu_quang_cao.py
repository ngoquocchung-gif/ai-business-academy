"""Thử quảng cáo mẫu của Google trên máy ảo: biểu ngữ, có thưởng, toàn màn hình, khi mở app. Dùng bản debug khóa PRO."""
import os, pathlib; os.environ['DUOI'] = '.debug'
# Dùng chung các hàm bấm, tìm, chụp của chay_thu.py; chỉ lấy phần khai báo, không chạy kịch bản của nó.
exec(pathlib.Path(__file__).with_name('chay_thu.py').read_text().split("adb('logcat', '-c', '-b', 'all')")[0])

def ad_on():
    focus = re.findall(r'mCurrentFocus=.*|topResumedActivity=.*|mFocusedApp=.*', adb('shell', 'dumpsys', 'window') + adb('shell', 'dumpsys', 'activity', 'activities'))
    return any('gms.ads.AdActivity' in f for f in focus)
def wait_ad(sec):
    for _ in range(sec):
        if ad_on(): return True
        time.sleep(1)
    return False
def close_ad():
    """Đóng quảng cáo mẫu: bấm nút đóng khi nó hiện, không được thì bấm quay lại."""
    for _ in range(25):
        if not ad_on(): return
        hit = [x for x in nodes() if re.search(r'close|đóng|continue to app|skip', x[0], re.I)]
        if hit:
            b = hit[-1][1]; adb('shell', 'input', 'tap', str((b[0] + b[2]) // 2), str((b[1] + b[3]) // 2))
        else: adb('shell', 'input', 'keyevent', '4')
        time.sleep(3)
    shot('khong_dong_duoc'); sys.exit('KHÔNG ĐÓNG ĐƯỢC QUẢNG CÁO')
def launch():
    adb('shell', 'am', 'force-stop', PKG); adb('shell', 'am', 'start', '-n', f'{PKG}/{BASE}.MainActivity')

bad = []
def check(ok, name):
    print('ĐẠT' if ok else 'HỎNG', name); alive()
    if not ok: bad.append(name)

adb('logcat', '-c', '-b', 'all'); adb('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1'); launch(); time.sleep(12)
start(); check(not ad_on(), 'lần mở đầu không có quảng cáo')
time.sleep(20); shot('bieu_ngu_tao')
# Biểu ngữ là khung web nằm ngay trên thanh tab.
tabs = [x for x in nodes() if x[0] == 'Công cụ'][-1][1]
check(any('WebView' in (x[2] or '') and x[1][3] <= tabs[1] + 4 for x in nodes()), 'biểu ngữ hiện trên thanh tab')
tap('Cá nhân', True); time.sleep(2); shot('ca_nhan_khong_bieu_ngu'); check(not any('WebView' in (x[2] or '') for x in nodes()), 'trang Cá nhân không có biểu ngữ')
tap('Công cụ', True); time.sleep(3); shot('bieu_ngu_cong_cu'); tap('Tạo', True); time.sleep(2)
# Kiểu miễn phí: kết quả đầu không có quảng cáo, kết quả sau có.
tap('Làm ảnh'); tap('Nền trắng đăng sàn'); find('Prompt của bạn'); back(); time.sleep(2); check(not ad_on(), 'kết quả đầu không kèm quảng cáo')
tap('Nền trắng đăng sàn'); find('Prompt của bạn'); back(); check(wait_ad(8), 'rời kết quả thứ hai thì có quảng cáo toàn màn hình'); shot('toan_man_hinh'); close_ad(); time.sleep(2)
shot('sau_quang_cao')
# Kiểu PRO: hỏi xem quảng cáo, xem xong thì ra kết quả.
top(); tap('Quảng cáo nền màu'); find('Xem quảng cáo, dùng 1 lần'); shot('hoi_xem_quang_cao')
tap('Xem quảng cáo, dùng 1 lần'); check(wait_ad(20), 'quảng cáo có thưởng mở'); time.sleep(18); shot('co_thuong'); close_ad(); time.sleep(3); shot('sau_co_thuong')
check(any('Prompt của bạn' in x[0] or 'Làm ra ảnh' in x[0] for x in nodes()), 'xem xong thì ra kết quả kiểu PRO')
back(); time.sleep(3); check(not ad_on(), 'vừa xem có thưởng thì không có thêm quảng cáo trong 3 phút')
launch(); time.sleep(10); check(not ad_on(), 'lần mở thứ hai không có quảng cáo')
# Lùi mốc quảng cáo cuối bằng cách đợi đủ 3 phút, rồi mở lần thứ ba.
time.sleep(185)
# Máy ảo chậm có thể tải không kịp 5 giây, nên cho thử vài lần mở.
for lan in range(4):
    launch()
    if wait_ad(12): break
check(ad_on(), f'từ lần mở thứ ba có quảng cáo mở app (thử {lan + 1} lần)'); shot('mo_app'); close_ad(); time.sleep(3); shot('sau_mo_app'); find('Bạn muốn làm gì?', scroll=2)
alive(); print('HỎNG:', bad); sys.exit(1 if bad else 0)
