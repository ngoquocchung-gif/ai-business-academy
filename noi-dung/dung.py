#!/usr/bin/env python3
"""Dựng nội dung từ noi-dung/ vào app (assets/content). Dừng nếu bài thiếu phần hoặc trùng.

Mỗi bài trong noi-dung/bai/<khóa>.txt:
# Tiêu đề          M: mục tiêu        V: ví dụ thực tế      B: bước 1 // bước 2 // bước 3
P: prompt          H: câu hỏi         + đáp án đúng => vì sao   - đáp án sai => vì sao (2 dòng)
T: bài tập         C: tiêu chí 1 // 2 // 3                   K: công cụ (bỏ trống là chatgpt)
Phần bổ sung từng bài (kết quả mẫu, lỗi hay gặp, bước thêm, đáp án sai viết lại) nằm trong noi-dung/them/<khóa>.txt.
@SP trong prompt là dòng thông tin sản phẩm của người học."""
import difflib, json, os, re, sys
G = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); N = G + '/noi-dung/'; A = G + '/app/src/main/assets/content/'; R = A
KHOA = [('nhap_mon', 'nm', 'Nhập môn sử dụng AI', 20), ('viet_prompt', 'vp', 'Kỹ thuật viết prompt', 30), ('thi_truong', 'tt', 'Nghiên cứu thị trường', 25), ('san_pham', 'sp', 'Tìm kiếm và phát triển sản phẩm', 25), ('noi_dung', 'nd', 'Viết nội dung bán hàng', 40), ('hinh_anh', 'ha', 'Tạo hình ảnh quảng cáo', 40), ('video', 'vd', 'Tạo video quảng cáo', 40), ('google_flow', 'gf', 'Tạo video bằng Google Flow', 10), ('facebook_zalo', 'fz', 'Facebook và Zalo', 35), ('tiktok', 'tk', 'TikTok Shop và Affiliate', 40), ('shopee', 'sh', 'Shopee và thương mại điện tử', 35), ('chot_don', 'cd', 'Chăm sóc khách hàng và chốt đơn', 30), ('tu_dong_hoa', 'td', 'Quản trị và tự động hóa', 40)]
SP = 'Sản phẩm: {san_pham}, giá {gia}. Khách hàng: {khach}. Ưu điểm có thật: {uu_diem}.'
CUOI = '\n\nChỉ dùng thông tin tôi cung cấp, không tự bịa số liệu. Thiếu gì thì hỏi lại tôi trước khi làm.'
ngành = json.load(open(A + 'industries.json')); BIEN = set(ngành[0]['vars']) | {'san_pham', 'gia', 'khach', 'uu_diem', 'kenh'}
TOOL = {'chatgpt', 'claude', 'gemini', 'canva', 'capcut', 'flow'}
loi = []

def doc_them(path):
    """noi-dung/them/<khóa>.txt: bổ sung cho bài thứ n. Q: kết quả mẫu, L: lỗi => cách sửa //, B: bước thêm, S: 1|câu thay cho đáp án sai thứ 1."""
    r = {}
    if os.path.exists(path):
        for k in re.split(r'(?m)^## ', open(path).read())[1:]:
            d = k.strip().split('\n'); r[int(d[0])] = {x[0]: x[3:].strip() for x in d[1:] if x.strip()}
    return r

def doc(path, course, dau, tu):
    if not os.path.exists(path): return []
    them = doc_them(path.replace('/bai/', '/them/'))
    out = []
    for khoi in re.split(r'(?m)^# ', open(path).read())[1:]:
        dong = [d for d in khoi.split('\n') if d.strip()]; b = {'t': dong[0].strip(), 'opt': []}; cur = None
        for d in dong[1:]:
            m = re.match(r'([MVBPHTCK]): (.*)', d)
            if m: cur = m[1]; b[cur] = m[2].strip().replace('\\n', '\n')
            elif re.match(r'[+-] ', d) and '=>' in d: x, w = d[2:].split('=>', 1); b['opt'].append(dict(text=x.strip(), ok=d[0] == '+', why=w.strip())); cur = None
            elif cur: b[cur] += '\n' + d.strip()
            else: loi.append(f'{b["t"]}: dòng lạ {d[:40]}')
        n = tu + len(out); id = f'{dau}{n:02d}'
        thieu = [k for k in 'MVBPHTC' if len(b.get(k, '')) < 12]
        if thieu or len(b['opt']) != 3 or sum(o['ok'] for o in b['opt']) != 1: loi.append(f'{id} {b["t"]}: thiếu {thieu}, {len(b["opt"])} đáp án'); continue
        th = them.get(n - tu + 1, {})
        if any(len(th.get(k, '')) < 40 for k in 'QLB') or th.get('L', '').count('=>') < 1: loi.append(f'{id} {b["t"]}: thiếu phần bổ sung (kết quả mẫu, lỗi hay gặp, bước thêm)'); continue
        if 'S' in th:
            so, chu = th['S'].split('|', 1); [o for o in b['opt'] if not o['ok']][int(so) - 1]['text'] = chu.strip()
        if max(b['opt'], key=lambda o: len(o['text']))['ok']: loi.append(f'{id}: đáp án đúng đang dài nhất, dễ đoán')
        # Đảo chỗ đáp án theo số bài để đáp án đúng không luôn đứng đầu.
        o = b['opt']; o = o[n % 3:] + o[:n % 3]
        buoc, tc = [[y.strip() for y in b[k].split('//')] for k in 'BC']
        buoc.append(th['B'])
        lh = [x.split('=>') for x in th['L'].split('//')]
        if len(buoc) < 3 or len(tc) < 3: loi.append(f'{id}: cần ít nhất 3 bước và 3 tiêu chí')
        tool = b.get('K', 'chatgpt').strip()
        if tool not in TOOL: loi.append(f'{id}: công cụ lạ {tool}')
        p = b['P'].replace('@SP', SP) + ('' if tool == 'flow' else CUOI)  # Flow vẽ theo từng chữ, không trò chuyện nên không kèm câu dặn
        out.append(dict(id=id, version=2, courseId=course, order=n, title=b['t'], goal=b['M'], outcome=b['T'].split('.')[0], minutes=10, tool=tool, free=False, steps=[
            dict(type='intro', title=b['t'], body='Ví dụ thực tế trước khi bắt đầu:', example=b['V']), dict(type='guide', title='Làm từng bước', body=b['M'], bullets=buoc),
            dict(type='prompt', title='Prompt cho bài này', body='Phần tô vàng là thông tin của bạn. Phần trong ngoặc vuông bạn tự điền trước khi gửi.', template=p, tool=tool),
            dict(type='sample', title='Kết quả tốt trông thế này', body='Ví dụ minh họa của một shop giả định, số liệu không có thật. So với kết quả bạn vừa nhận.', example=th['Q'], tip='Lỗi hay gặp', bullets=[f'{a.strip()}. Cách sửa: {c.strip()}' for a, c in lh]),
            dict(type='choice', title=b['H'], options=o), dict(type='result', title='Làm bài tập và lưu lại', body=b['T'], saveTitle=b['t']),
            dict(type='checklist', title='Tự chấm trước khi dùng', body='Thiếu điểm nào, nhờ AI sửa đúng điểm đó.', bullets=tc)]))
    return out

def ghi(p, d): os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w').write(json.dumps(d, ensure_ascii=False, separators=(',', ':')))
def trung(ten, ds, nguong):
    """So từng cặp có nhiều từ chung; báo khi giống nhau quá ngưỡng."""
    bo = [(i, set(re.findall(r'\w+', s.lower()))) for i, s in ds]
    for a in range(len(bo)):
        for b in range(a):
            x, y = bo[a][1], bo[b][1]
            if len(x & y) / max(1, len(x | y)) > nguong and difflib.SequenceMatcher(None, ds[a][1], ds[b][1]).ratio() > nguong: loi.append(f'{ten} giống nhau: {ds[b][0]} / {ds[a][0]}: {ds[a][1][:70]}')

bai = []
for c, d, ten, so in KHOA:
    b = doc(N + f'bai/{c}.txt', c, d, 6 if c == 'nhap_mon' else 1); co = len(b) + (5 if c == 'nhap_mon' else 0)
    if b and co != so: loi.append(f'{ten}: có {co}/{so} bài')
    bai += b
trung('Tiêu đề', [(l['id'], l['title']) for l in bai], .8); trung('Prompt', [(l['id'], l['steps'][2]['template'].removesuffix(CUOI).replace(SP, '')) for l in bai], .7); trung('Câu hỏi', [(l['id'], l['steps'][4]['title']) for l in bai], .8); trung('Kết quả mẫu', [(l['id'], l['steps'][3]['example']) for l in bai], .7); trung('Ví dụ', [(l['id'], l['steps'][0]['example']) for l in bai], .75)

mau = []; ids = set()

# Gom các nhóm nhỏ thành ít nhãn lọc trong app. Nhóm không có ở đây là tên nghề: xếp vào "Theo nghề".
GOM = {k: v for v, ks in {
    'Viết quảng cáo': 'Viết quảng cáo|Bài bán hàng|Tiêu đề và mở đầu|Bài kể chuyện|Biên tập và giọng văn|Đóng gói thông điệp|Quảng cáo địa phương|Facebook, Zalo',
    'Ưu đãi và dịp lễ': 'Ưu đãi|Mở hàng và ngày lễ|Sự kiện nhỏ',
    'Kịch bản video': 'Kịch bản|Kịch bản video|Video|TikTok|Podcast và giọng nói',
    'Livestream': 'Livestream',
    'Ảnh và video': 'Tạo ảnh và video|Ảnh|Hình ảnh cửa hàng',
    'Sàn và tìm kiếm': 'SEO sản phẩm|SEO và trang web|Sàn bán hàng',
    'Chăm sóc khách': 'Chăm sóc khách hàng|Chăm sóc khách|Kịch bản tư vấn|Khách hàng thân thiết|Trải nghiệm khách|Cộng đồng|Email|Dịch và khách nước ngoài|Xử lý khủng hoảng nhỏ',
    'Nghiên cứu': 'Nghiên cứu|Nghiên cứu khách hàng|Nghiên cứu đối thủ|Đo lường',
    'Ý tưởng nội dung': 'Ý tưởng nội dung|Nội dung',
    'Sản phẩm': 'Sản phẩm|Quản lý sản phẩm|Định vị và thương hiệu',
    'Kế hoạch': 'Lập kế hoạch kinh doanh|Bán hàng cho người mới|Mục tiêu 30 ngày|Kỹ năng cá nhân người bán',
    'Chi phí': 'Phân tích chi phí',
    'Vận hành': 'Quản trị|Tự động hóa|Kho và đóng gói|Giao hàng|Nhân sự nhỏ|Biểu mẫu và tài liệu bán hàng|Bền vững và giảm rác',
    'Hợp tác và bán sỉ': 'Bán sỉ|Nhà cung cấp|Affiliate|Đàm phán và hợp tác',
    'An toàn': 'Rủi ro và an toàn|Tuân thủ và minh bạch',
    'Dùng AI': 'Cơ bản|Viết prompt|Dùng AI hiệu quả|Hỏi nhanh mỗi ngày',
}.items() for k in ks.split('|')}

def them(id, title, channel, group, template, tool, industry=''):
    if id in ids: loi.append('trùng mã ' + id)
    ids.add(id)
    if group not in GOM: channel = group
    group = GOM.get(group, 'Theo nghề')
    mau.append(dict(id=id, title=title, channel=channel, group=group, template=template, tool=tool, industry=industry))
NHOM = dict(nm='Cơ bản', vp='Viết prompt', tt='Nghiên cứu', sp='Sản phẩm', nd='Viết quảng cáo', ha='Ảnh', vd='Video', gf='Video', fz='Facebook, Zalo', tk='TikTok', sh='Sàn bán hàng', cd='Chăm sóc khách', td='Quản trị')
for l in bai: them('b_' + l['id'], l['title'], 'Mọi kênh', NHOM[l['id'][:2]], l['steps'][2]['template'], l['tool'])
# noi-dung/mau/<ngành hoặc chung>_*.txt: dòng "## Nhóm | Kênh | công cụ", rồi mỗi dòng "Tên mẫu :: nội dung". Viết yêu cầu trước, gọi món bằng {san_pham}; dòng thông tin @SP để riêng ở cuối sau \\n\\n, không chèn @SP giữa câu.
import glob
for f in sorted(glob.glob(N + 'mau/*.txt')):
    ng = next((i['id'] for i in ngành if os.path.basename(f).startswith(i['id'])), ''); dau = os.path.basename(f)[:-4]; nh = None; k = 0
    for d in open(f):
        d = d.strip()
        if not d: continue
        if d.startswith('## '): nh = [x.strip() for x in d[3:].split('|')]; continue
        if '::' not in d: loi.append(f'{dau}: dòng lạ {d[:50]}'); continue
        t, p = [x.strip().replace('\\n', '\n') for x in d.split('::', 1)]; k += 1
        if '@SP' in p.split('\n\n')[0]: loi.append(f'{dau} {t}: @SP nằm giữa câu')
        if len(p) < 60: loi.append(f'{dau} {t}: quá ngắn')
        them(f'{dau}_{k:03d}', t, nh[1], nh[0], p.replace('@SP', SP) + CUOI, nh[2] if len(nh) > 2 else 'chatgpt', ng)
trung('Mẫu', [(m['id'], m['template'].removesuffix(CUOI).replace(SP, '') if m['id'].startswith('b_') else m['template'].split('\n\n')[0]) for m in mau], .8)
for x in bai + mau:
    la = set(re.findall(r'\{(\w+)\}', json.dumps(x, ensure_ascii=False))) - BIEN
    if la: loi.append(f'{x["id"]}: chỗ điền lạ {la}')

if loi: print('\n'.join(loi)); sys.exit(f'{len(loi)} lỗi')
from phan_loai import VIEC, HAY_DUNG, TAY, VI_DU, gan
mien = json.load(open(R + 'prompts_free.json'))
for x in mau + mien['prompts']: gan(x)
moi = mau + mien['prompts']; co = {x['id'] for x in moi}
for x in moi:
    if x['need'] not in VIEC or not 20 <= len(x['gives']) <= 110 or re.search(r'[\[\]{}]', x['gives']): loi.append(f"{x['id']} {x['title']}: mô tả chưa ổn: {x['gives']}")
loi += [f'mã không có thật: {i}' for i in list(TAY) + list(VI_DU) + sum(HAY_DUNG.values(), []) if i not in co] + [f'{k}: {sum(x["need"] == k and x["top"] > 0 for x in moi)} việc hay dùng' for k, v in HAY_DUNG.items() if sum(x['need'] == k and x['top'] > 0 for x in moi) != len(v)]
if loi: print('\n'.join(loi)); sys.exit(f'{len(loi)} lỗi')
ghi(R + 'prompts_pro.json', dict(prompts=mau))
open(R + 'prompts_free.json', 'w').write(json.dumps(mien, ensure_ascii=False, indent=1) + '\n')
if len(bai) != 405 or len(mau) != 2010: sys.exit(f'Cần đủ 405 mẫu theo bài và 2010 mẫu, đang có {len(bai)} và {len(mau)}')
print(f'{len(mau)} mẫu prompt, không trùng')
