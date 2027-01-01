"""Xếp mỗi công cụ vào một việc người bán cần, và viết một dòng "bạn nhận được gì" lấy từ chính nội dung công cụ.
Chỗ máy viết chưa gọn thì sửa tay trong noi-dung/sua-tay.txt: mã | nhóm (bỏ trống nếu đúng rồi) | dòng mô tả."""
import os, re
VIEC = dict(khach='Trả lời khách', bai='Viết bài đăng', anh='Làm ảnh', video='Làm video, live', tien='Giá bán, lời lỗ', kehoach='Kế hoạch, ý tưởng', san='Bán trên sàn', shop='Quản lý shop', ai='Mẹo dùng AI')
THEO_NHOM = {'Viết quảng cáo': 'bai', 'Ưu đãi và dịp lễ': 'bai', 'Kịch bản video': 'video', 'Livestream': 'video', 'Ảnh và video': 'anh', 'Sàn và tìm kiếm': 'san', 'Chăm sóc khách': 'khach', 'Nghiên cứu': 'kehoach', 'Ý tưởng nội dung': 'kehoach',
    'Sản phẩm': 'kehoach', 'Kế hoạch': 'kehoach', 'Chi phí': 'tien', 'Vận hành': 'shop', 'Hợp tác và bán sỉ': 'shop', 'An toàn': 'shop', 'Dùng AI': 'ai'}
ANH = re.compile(r'^(Dùng ảnh|Trong ảnh|Tạo (\d+ )?(ảnh|hình|phiên bản nền)|Đặt \{san_pham\} (từ ảnh|lên nền|cạnh)|Tạo (cảnh|hai ảnh|\d+ bối cảnh)|Xóa \[VẬT\]|Chỉnh ảnh|Vẽ hình|Đổi nền|Tách \{san_pham\}|Ảnh 1 là|Ảnh vừa tạo)')
LUAT = [('anh', r'^ảnh|bố cục ảnh|hướng dẫn chụp|chụp ảnh'), ('khach', r'\b(tin nhắn|tin nhắc|tin báo|tin xác nhận|tin hỏi|tin trả lời|tin mời|viết tin|soạn tin|\d+ tin|trả lời khách|câu trả lời|lời thoại|phản hồi|bộ tin|tin đề nghị|câu hỏi tư vấn|hỏi khách|cách nói|cách trả lời|email|hướng dẫn khách|dặn khách)\b'),
    ('video', r'\b(kịch bản|video|livestream|quay)\b'), ('tien', r'\b(tính (giá|chi phí|lãi|lỗ|tiền|điểm|số)|giá vốn|chi phí|lãi|lỗ|hòa vốn|định giá|bảng giá)\b'), ('bai', r'\b(bài|caption|tiêu đề|quảng cáo|khẩu hiệu|story)\b'),
    ('kehoach', r'\b(kế hoạch|lịch|ý tưởng|thực đơn|chọn|dự báo)\b'), ('shop', r'.')]
LAM = 'viết|lập|thiết kế|soạn|tạo|lên|làm|đề xuất|gợi ý|dựng|xây|chuẩn bị|liệt kê|trình bày|vẽ|đưa|cho|trả về|ghi'
NGHI = 'so|tóm|trả|bố cục|ước lượng|góp ý|phân nhóm|rà soát|nhắc lại|tính|so sánh|phân tích|chấm|kiểm tra|kiểm|đổi|sắp xếp|sắp|xếp|nhóm|chia|chọn|tìm|đọc|rút gọn|rút|tóm tắt|dịch|biên tập|sửa|soát|đánh giá|chỉ ra|hỏi|trả lời|đóng vai|phỏng vấn|dự báo|giải thích|biến|chuyển|hướng dẫn|cộng|đặt|dùng|tách|xóa|chỉnh|nêu|giúp tôi|giúp|nhắc|mô phỏng|xác định|phân loại|ước tính|tổng hợp|bóc|điền|bổ sung|thêm|thay|đoán|lọc|gom|đối chiếu|hoàn thiện|nghĩ|định|chẩn đoán|quy đổi|lấy|nâng|mở rộng|viết lại|phân|kể|đếm|thực hiện|kết hợp|ghép|giữ|mô tả|tả|đo|thử|bắt đầu|đóng|minh họa|cắt|xem|theo dõi|phản biện|lồng'
BIEN = {'san_pham': 'món của bạn', 'gia': 'giá', 'khach': 'khách của bạn', 'uu_diem': 'ưu điểm thật', 'kenh': 'kênh của bạn'}

def cho_trong(m):
    x = m.group(1).strip()
    if re.match(r'(GHI|DÁN|ĐÍNH KÈM|SỐ$|X$|GIÁ$)', x): return '' if x not in ('GIÁ', 'SỐ') else ('giá bạn ghi' if x == 'GIÁ' else 'vài')
    x = re.split(r'[,;:]', x)[0].lower()
    return x if 2 < len(x) < 32 else ''
def goi(s):
    s = re.sub(r'\[([^\]]+)\]', cho_trong, s.replace('\x01', ''))
    s = re.sub(r'\{(\w+)\}', lambda m: BIEN.get(m.group(1), ''), s)
    s = re.sub(r'\s+([,.;:)])', r'\1', re.sub(r'\s{2,}', ' ', s)); s = re.sub(r'\(\s*\)|“”|""', '', s); s = re.sub(r'[,:]\s*([,.;])', r'\1', s)
    s = re.sub(r'\b(\w+) \1\b', r'\1', s)
    s = re.sub(r'\btôi\b', 'bạn', s).replace('của bạn bạn', 'bạn')
    return s.strip(' ,;:.')
def gon(s, n=96):
    """Cắt ở chỗ ngắt câu, không cắt giữa ý."""
    s = s.strip(' ,;:.')
    if len(s) <= n: return s
    cho = [m.start() for m in re.finditer(r'[;,:.]| \(', s[:n])]
    cho = [c for c in cho if c > 36]
    return s[:cho[-1]].strip(' ,;:.(') if cho else s[:s[:n].rfind(' ')].strip(' ,;:.(')
def mo_ta(template):
    dau = template.split('\n\nChỉ dùng')[0].replace('\n', ' ')
    dau = re.split(r'(Sản phẩm: \{|Tiệm của tôi:|Bất động sản: \{|Tình huống cụ thể:|Món cần tính:)', dau)[0]
    dau = re.sub(r'\[[^\]]*\]', lambda m: m.group(0).replace('.', '·'), dau)
    cau = [c.strip() for c in re.split(r'(?<=[.!?])\s+|(?<=\x01)[:.]? |(?<=:) (?=[A-ZĐ“])', re.sub(r'\[(DÁN|GHI)[^\]]*\]”?(?=[:.]? (?:[A-ZĐ]))', '\x01', dau.replace(', giá {gia}', ''))) if c.strip()]
    for c in cau:
        m = re.match(rf'(Hãy )?({LAM}) (?=\S)(.+)', c, re.I)
        if m and m.group(3).lower().split()[0] not in ('tôi', 'mình', 'lại'): d = goi(m.group(3)); break
        m = re.match(rf'(Hãy )?(?:{NGHI})\b(?!:).+', c, re.I)
        if m: d = goi(re.sub(r'^Hãy ', '', c)); break
        m = re.search(rf'[,:] (?:hãy )?({LAM}) (.+)', c)
        if m: d = goi(m.group(2)); break
        m = re.search(rf'[,:] (?:hãy )?((?:{NGHI})\b.+)', c)
        if m: d = goi(m.group(1)); break
    else: return ''
    d = gon(d.replace('·', '.'))
    return d[:1].upper() + d[1:]
def viec(x):
    t = x['template']
    if t.startswith('Tạo video'): return 'video'
    if ANH.match(t): return 'anh'
    g = x['group']; ngan = (x['title'] + '. ' + t.split('\n')[0]).lower()
    if g in ('Ảnh và video', 'Theo nghề'):
        if g == 'Ảnh và video' and re.search(r'ảnh|hình|chụp|nền|góc', ngan) : return 'anh'
        return next(k for k, r in LUAT if re.search(r, ngan))
    return THEO_NHOM[g]
def sua_tay(f):
    r = {}
    if os.path.exists(f):
        for d in open(f):
            if d.strip() and not d.startswith('#'): a = [y.strip() for y in d.split('|', 2)]; r[a[0]] = a[1:]
    return r

# Việc hay dùng nhất của mỗi nhóm, theo thứ tự hiện trong app.
HAY_DUNG = {k: v.split() for k, v in dict(
    khach='tl_che_dat tl_im_lang khach_cu chung_3_007 chung_3_015 chung_3_018 chung_3_012 chung_3_016 chung_3_023',
    bai='fb_ban_hang quang_cao chung_1_020 chung_1_012 chung_8_001 chung_1_040 chung_1_048 chung_1_069 chung_1_068',
    anh='anh_doi_nen chung_4_043 chung_4_040 chung_4_041 chung_4_042 chung_4_062 chung_4_055 chung_4_061',
    video='tiktok_30s video livestream chung_2_001 chung_2_007 chung_2_006 chung_2_015 chung_2_045 chung_2_052',
    tien='chi_phi chung_5_029 chung_5_028 chung_5_045 chung_5_033 chung_5_032 chung_5_036 chung_5_037',
    kehoach='ke_hoach_7 chung_2_030 doi_thu chung_2_031 chung_5_006 chung_5_007 chung_5_013 chung_10_043',
    san='mo_ta chung_3_042 chung_3_048 chung_3_044 chung_3_046 chung_3_058 chung_3_062 chung_3_055',
    shop='chung_6_010 chung_6_034 chung_6_044 chung_6_046 chung_5_060 chung_5_061 chung_6_013 chung_6_014',
    ai='chung_6_080 chung_6_079 chung_6_081 chung_10_023 chung_10_029 chung_10_026').items()}
TAY = sua_tay(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sua-tay.txt'))
VI_DU = {d.split('|', 1)[0].strip(): d.split('|', 1)[1].strip().replace('\\n', '\n') for d in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'vi-du.txt')) if '|' in d and not d.startswith('#')}
def gan(x):
    """Thêm need (nhóm việc), gives (nhận được gì), top (thứ hạng hay dùng, 0 là không)."""
    n, g = TAY.get(x['id'], ['', ''])
    x['need'] = n or viec(x); x['gives'] = g or mo_ta(x['template'])
    x['sample'] = VI_DU.get(x['id'], '')
    x['top'] = HAY_DUNG[x['need']].index(x['id']) + 1 if x['id'] in HAY_DUNG.get(x['need'], []) else 0
    return x
