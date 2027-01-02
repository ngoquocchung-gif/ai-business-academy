"""Chụp màn hình sạch để làm ảnh giới thiệu trên cửa hàng."""
import os
os.environ['DUOI'] = '.thu'
src = open('tools/chay_thu.py').read(); exec(src[:src.index("adb('logcat', '-c'")])
adb('shell', 'settings', 'put', 'global', 'hide_error_dialogs', '1')
adb('shell', 'settings', 'put', 'global', 'sysui_demo_allowed', '1')
def demo(*a): adb('shell', 'am', 'broadcast', '-a', 'com.android.systemui.demo', '-e', 'command', *a)
def sach():
    demo('enter'); demo('clock', '-e', 'hhmm', '0900'); demo('notifications', '-e', 'visible', 'false'); demo('battery', '-e', 'level', '100', '-e', 'plugged', 'false'); demo('network', '-e', 'wifi', 'show', '-e', 'level', '4', '-e', 'fully', 'true', '-e', 'mobile', 'hide')
may = subprocess.Popen([sys.executable, 'tools/may_chu_gia.py'], stdout=open('may_chu_gia.log', 'w'), stderr=subprocess.STDOUT); time.sleep(2)
adb('shell', 'am', 'start', '-W', '-n', f'{PKG}/{BASE}.MainActivity'); time.sleep(8); sach(); alive()
tap('Tiếp tục', True, 0); tap('Áo sơ mi linen nữ', True)
for t in ('nữ văn phòng 25 đến 35 tuổi', 'vải thoáng mát', 'có đủ size S đến XL'): tap(t, True)
tap('Tiếp tục', True, 0); tap('Bắt đầu', True, 0); find('Chụp món hàng của bạn')
tap('Cá nhân', True, 0); tap('Khóa dùng AI', True); [swipe() for _ in range(2)]
b = [x for x in nodes() if 'EditText' in x[2]][-1][1]; adb('shell', 'input', 'tap', str(sum(b[::2]) // 2), str(sum(b[1::2]) // 2)); time.sleep(1)
adb('shell', 'input', 'text', 'AIza' + 'KeyGia123' * 4); back(); tap('Kiểm tra và lưu', True); time.sleep(6); alive()
back(); tap('Tạo', True, 0); top(); sach(); shot('ch_dau')
tap('Làm ảnh', True); tap('Có người mẫu', True); shot('ch_anh'); back()
top(); tap('Làm video', True); tap('Có người mẫu', True); shot('ch_video'); back()
top(); tap('Viết bài', True); shot('ch_kieu_bai'); tap('Bài bán hàng Facebook', True); time.sleep(5); find('Đọc khi quay'); top(); shot('ch_bai'); back(2)
top(); tap('Quay và live', True); tap('Live bán hàng', True); shot('ch_live')
tap('Lời mở đầu livestream', True); tap('Ra kết quả', True); time.sleep(5); tap('Đọc khi quay', True); tap('Chạy chữ', True, 0); time.sleep(2); tap('Dừng', True, 0); shot('ch_doc'); back(4)
if not [x for x in nodes() if x[0] == 'Công cụ']: back()
tap('Công cụ', True, 0); shot('ch_cong_cu'); tap('Lịch đăng', True, 0); shot('ch_lich'); tap('Tạo', True, 0); top()
adb('shell', 'pm', 'grant', PKG, 'android.permission.RECORD_AUDIO'); tap('Trợ lý', True, 0); cho('Đã mở công cụ', 80); sach(); shot('ch_tro_ly')
print('XONG', n)
