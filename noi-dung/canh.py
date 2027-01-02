"""Vẽ tranh nhỏ cho từng kiểu ở màn hình Tạo, để người bán nhìn là biết kết quả sẽ ra sao. Chạy: python3 noi-dung/canh.py
Khung 120x90. Mỗi dòng: f|màu|đường nét (tô), s|màu|độ dày|đường nét (viền), p|x tâm|y tâm|cỡ|góc xoay (món hàng theo ngành).
Kiểu có người mẫu có thêm bản "+cam": ngành thời trang thì mặc lên người, ngành khác thì cầm trên tay."""
import json, math, os
MANGO, PINK, BLUSH, LEAF, MINT, CREAM, NIGHT, WOOD, WHITE = 'FFC53D', 'D42A6B', 'FFDDE8', '0B4635', 'CBE7DA', 'F7F1DC', '14231D', 'D9A25C', 'FFFFFF'
SKIN, HAIR, SKY, WOOD2, GREY, SAND = 'F0C29B', '2B1D17', 'BFE0EA', 'B87A4B', 'E4E9E6', 'F2DDAE'
def n(v): return f'{v:.1f}'.rstrip('0').rstrip('.')
def F(d, c): return f'f|{c}|{d}'
def S(d, c=NIGHT, w=1.4): return f's|{c}|{n(w)}|{d}'
def R(x, y, w, h, c, r=0):
    if not r: return F(f'M{n(x)} {n(y)}h{n(w)}v{n(h)}h{n(-w)}Z', c)
    return F(f'M{n(x+r)} {n(y)}h{n(w-2*r)}a{r} {r} 0 0 1 {r} {r}v{n(h-2*r)}a{r} {r} 0 0 1 {-r} {r}h{n(-(w-2*r))}a{r} {r} 0 0 1 {-r} {-r}v{n(-(h-2*r))}a{r} {r} 0 0 1 {r} {-r}Z', c)
def E(x, y, a, b, c): return F(f'M{n(x-a)} {n(y)}a{n(a)} {n(b)} 0 1 0 {n(2*a)} 0a{n(a)} {n(b)} 0 1 0 {n(-2*a)} 0Z', c)
def C(x, y, r, c): return E(x, y, r, r, c)
def B(c): return R(0, 0, 120, 90, c)
def P(x, y, z, rot=0, shade=True): return ([E(x, y + z * .45, z * .38, z * .06, '2E14231D')] if shade else []) + [f'p|{n(x)}|{n(y)}|{n(z)}|{rot}']
def leaf(x, y, s=1, c='2F8F6B'): return F(f'M{n(x)} {n(y)}q{n(-9*s)} {n(-6*s)} {n(-4*s)} {n(-18*s)}q{n(10*s)} {n(5*s)} {n(4*s)} {n(18*s)}Z', c)
def plant(x, y, s=1): return [leaf(x, y, s), leaf(x + 5 * s, y, .8 * s, '4FB08A'), R(x - 5 * s, y - 1, 12 * s, 8 * s, PINK, 1)]
def window(x, y, w=30, h=36): return [R(x, y, w, h, 'E8F6FA'), S(f'M{x} {y}h{w}v{h}h{-w}ZM{x+w/2} {y}v{h}M{x} {y+h/2}h{w}', WHITE, 2)]
def table(y, c=WOOD): return [R(0, y, 120, 90 - y, c), R(0, y, 120, 2.5, '33FFFFFF')]
def awning(x, y, w, h=8, k=6):
    s = w / k; return [F(f'M{n(x+i*s)} {y}h{n(s)}v{h}a{n(s/2)} {n(s/2)} 0 0 1 {n(-s)} 0Z', PINK if i % 2 == 0 else BLUSH) for i in range(k)]
def person(x, y, wear, hair='nu', big=1.0, tee=MINT, legs='3C5A78', skin=SKIN, phone=False, hands=True, z=1.0):
    """Nửa người, tâm ngực ở (x, y)."""
    def q(a, b): return f'{n(x+a*z)} {n(y+b*z)}'
    w = big; out = []
    if hair == 'nu': out.append(F(f'M{q(-11,-30)}Q{q(-13,-46)} {q(0,-46)}Q{q(13,-46)} {q(11,-30)}L{q(13,-10)}H{n(x-13*z)}Z', HAIR))
    out += [F(f'M{q(-13*w,16)}L{q(-15*w,60)}H{n(x+15*w*z)}L{q(13*w,16)}Z', legs), F(f'M{q(-4,-26)}H{n(x+4*z)}V{n(y-14*z)}H{n(x-4*z)}Z', skin)]
    if wear:
        out += [S(f'M{q(-18*w,0)}L{q(-20*w,26)}M{q(18*w,0)}L{q(20*w,26)}' if not phone else f'M{q(-18*w,0)}L{q(-20*w,26)}M{q(18*w,0)}L{q(15,-26)}', skin, 6 * z), *[l for l in P(x, y - .5 * z, 52 * z * (1 + (w - 1) * .9), 0, False)]]
    else:
        out += [F(f'M{q(-15*w,30)}L{q(-19*w,-8)}Q{q(-18*w,-17)} {q(-7,-19)}H{n(x+7*z)}Q{q(18*w,-17)} {q(19*w,-8)}L{q(15*w,30)}Z', tee)]
        out += P(x, y + 4 * z, 32 * z, 0, False)
        out += [S(f'M{q(-18*w,-6)}L{q(-20*w,14)}L{q(-9,17)}' + ('' if phone else f'M{q(18*w,-6)}L{q(20*w,14)}L{q(9,17)}'), skin, 6 * z)] + ([S(f'M{q(18*w,-4)}L{q(15,-26)}', skin, 6 * z)] if phone else [])
    out += [E(x, y - 32 * z, 9 * z, 10.5 * z, skin)]
    top = {'nu': f'M{q(-10,-30)}Q{q(-11,-45)} {q(0,-44.5)}Q{q(11,-45)} {q(10,-30)}Q{q(7,-39)} {q(-2,-39)}Q{q(-8,-38)} {q(-10,-30)}Z', 'nam': f'M{q(-10,-33)}Q{q(-11,-46)} {q(1,-46)}Q{q(12,-45)} {q(10,-33)}Q{q(8,-38)} {q(0,-39)}Q{q(-8,-39)} {q(-10,-33)}Z'}
    out.append(F(top['nam' if hair == 'nam' else 'nu'], 'A7A29C' if hair == 'bac' else HAIR))
    if hair == 'bac': out.append(C(x, y - 46 * z, 5 * z, 'A7A29C'))
    out.append(S(f'M{q(-3.5,-32)}v.2M{q(3.5,-32)}v.2M{q(-3,-27.5)}Q{q(0,-25.5)} {q(3,-27.5)}', NIGHT, 1.3 * z))
    if phone: out.append(R(x + 10 * z, y - 38 * z, 9 * z, 16 * z, NIGHT, 1.5))
    return out
def hand(x, y, s=1, flip=1):
    """Bàn tay ngửa đỡ từ dưới lên, lòng bàn tay ở (x, y)."""
    return [S(f'M{n(x+10*flip)} {n(y+46)}L{n(x+4*flip)} {n(y+12)}', SKIN, 15 * s), E(x, y + 6, 17 * s, 9 * s, SKIN)]
def grip(x, y, s=1, flip=1):
    return [S(' '.join(f'M{n(x+(i*6-9)*s*flip)} {n(y+7*s)}v{n(-9*s)}' for i in range(4)), SKIN, 5 * s), S(' '.join(f'M{n(x+(i*6-6)*s*flip)} {n(y+5*s)}v{n(-6*s)}' for i in range(3)), 'D9A37B', .8)]
def side(x, y, flip=1, s=1):
    """Bàn tay đưa vào từ cạnh. flip 1 là từ trái sang."""
    f = flip; return [S(f'M{n(x-50*f)} {n(y+16)}L{n(x-10*f)} {n(y+4)}', SKIN, 13 * s), E(x - 5 * f, y + 2, 10 * s, 8 * s, SKIN), S(' '.join(f'M{n(x-2*f)} {n(y-4+i*4.2)}h{n(9*f)}' for i in range(4)), SKIN, 3.8 * s)]
def arrow(d, tip, a): # mũi tên chuyển động
    x, y = tip; h = 6; p = [(x + h * math.cos(math.radians(a + k)), y + h * math.sin(math.radians(a + k))) for k in (150, 210)]
    return [S(d, PINK, 2.6), S(f'M{n(p[0][0])} {n(p[0][1])}L{x} {y}L{n(p[1][0])} {n(p[1][1])}', PINK, 2.6)]
def box(x, y, w=46, h=24): return [F(f'M{x-w/2} {y}l-9 -11M{x-w/2} {y}', WOOD2), R(x - w / 2, y, w, h, WOOD), R(x - w / 2, y, w, 4, WOOD2), R(x - 4, y, 8, h, 'E8BE82')]
def lines(x, y, w, k, c='C7D2CC', gap=6, h=2.6): return [R(x, y + i * gap, w * (1 if i < k - 1 else .6), h, c, 1.3) for i in range(k)]
def phone(x, y, w=40, h=74, c=WHITE): return [R(x - w / 2 - 2, y - 2, w + 4, h + 4, NIGHT, 5), R(x - w / 2, y, w, h, c, 3)]
def bubble(x, y, w, h, c, left=True): return [R(x, y, w, h, c, 5), F(f'M{x+7} {y+h-1}l-4 7l11 -7Z' if left else f'M{x+w-7} {y+h-1}l4 7l-11 -7Z', c)]
def star(x, y, r, c=MANGO): return F('M' + 'L'.join(f'{n(x+(r if i%2==0 else r*.45)*math.sin(i*math.pi/5))} {n(y-(r if i%2==0 else r*.45)*math.cos(i*math.pi/5))}' for i in range(10)) + 'Z', c)
def blossom(x, y, s=1, c=MANGO): return [C(x + 3.2 * s * math.cos(a), y + 3.2 * s * math.sin(a), 2.3 * s, c) for a in [i * 2 * math.pi / 5 for i in range(5)]] + [C(x, y, 1.4 * s, PINK)]

street = [B('CFE6EC'), R(0, 20, 26, 60, 'F3D9A4'), R(26, 32, 20, 48, 'E9B7A0'), R(82, 26, 38, 54, 'F6E7C1'), *awning(82, 48, 38), R(6, 30, 8, 10, WHITE), R(6, 48, 8, 10, WHITE), R(0, 78, 120, 12, 'B9C3BE'), C(104, 12, 7, MANGO)]
cafe = [B('E9D3B8'), *window(8, 10, 34, 40), R(0, 66, 120, 24, 'A4683E'), S('M92 0V18', NIGHT, 1.2), F('M80 30a12 12 0 0 1 24 0Z', MANGO)]
office = [B('DDE8EE'), *window(76, 8, 34, 34), R(8, 14, 26, 18, WHITE), *lines(11, 18, 18, 3, 'BFD3DC', 4, 1.6), R(0, 72, 120, 18, 'C9A77C')]
mirror = [B('F1DDE3'), R(0, 78, 120, 12, 'D9B9A0'), R(30, 2, 60, 84, WOOD2, 6), R(34, 6, 52, 76, 'F7F3F0', 4), F('M40 30L62 6h10L40 44Z', '66FFFFFF')]
studio = [B('EEF1EF'), F('M0 66Q60 74 120 66V90H0Z', 'DDE3E0')]
beach = [B('FFD79A'), C(92, 26, 11, 'FFF1C9'), R(0, 44, 120, 18, '6FB7C6'), S('M6 50h16M70 54h20M98 49h14', 'BFE0EA', 1.5), F('M0 62Q60 54 120 64V90H0Z', SAND)]
home = [B('E9EFE6'), R(64, 40, 56, 34, 'B7C9B8', 6), R(60, 52, 60, 22, '9DB49F', 5), *plant(14, 62, 1.2), R(0, 74, 120, 16, 'CFAE86')]
shop = [B('F6EBD6'), *awning(0, 0, 120, 12, 10), R(6, 34, 108, 3, WOOD2), *[R(x, 24 if i % 2 else 21, 9, 10 if i % 2 else 13, c, 1.5) for i, (x, c) in enumerate([(12, MINT), (25, PINK), (84, MANGO), (98, SKY)])], R(0, 70, 120, 20, WOOD)]

def models(key, back, **kw):
    front = kw.pop('front', []); at = kw.pop('at', (60, 56)); extra = kw.pop('over', [])
    cv[key] = back + person(*at, True, **kw) + extra + front; cv[key + '+cam'] = back + person(*at, False, **kw) + extra + front
cv = {}
# Ảnh: chỉ sản phẩm
cv['anh_nen_trang'] = [B(WHITE), *P(60, 44, 70)]
cv['anh_nang_som'] = [B('FBEBCB'), *window(8, 6, 34, 44), F('M42 6L104 62H56L42 50Z', '66FFFFFF'), *table(62), *plant(104, 58, 1.1), *P(64, 43, 52)]
cv['anh_nen_mau'] = [B(PINK), C(60, 45, 36, 'E9578F'), *P(60, 45, 62)]
cv['anh_bay_phang'] = [B('DCE9E2'), R(70, 10, 36, 48, WHITE, 2), *P(48, 47, 62, -10, False), C(98, 68, 10, WHITE), C(98, 68, 7, WOOD2), leaf(20, 30, 1.1), leaf(27, 28, .9, '4FB08A'), S('M84 20h14M84 26h9', 'C7D2CC', 2)]
cv['anh_treo_moc'] = [B('EFE7DA'), R(0, 82, 120, 8, 'D8C7AE'), S('M8 12H112', WOOD2, 3), S('M60 12v6q6 0 6 5', NIGHT, 1.8), *P(60, 50, 60, 0, False)]
cv['anh_lo_lung'] = [B(SKY), E(60, 82, 24, 3.5, '3314231D'), E(18, 24, 12, 5, WHITE), E(102, 34, 13, 5, WHITE), *P(60, 40, 58, -8, False), S('M34 74v-5M60 76v-5M86 74v-5', WHITE, 2)]
cv['anh_can_chat_lieu'] = [B(MINT), *P(40, 62, 150, 0, False), C(84, 34, 24, NIGHT), C(84, 34, 21.5, CREAM), S(' '.join(f'M{66+i*6} {24+abs(i-3)*2}V{44-abs(i-3)*2}' for i in range(7)) + ' ' + ' '.join(f'M{68+abs(i-2)*2} {24+i*5}H{100-abs(i-2)*2}' for i in range(5)), WOOD, 1.2), S('M101 51L113 64', NIGHT, 5)]
cv['anh_buc_cao_cap'] = [B('2A2F45'), E(60, 30, 50, 34, '3D4463'), E(60, 74, 36, 8, 'AEB4C8'), R(24, 74, 72, 16, '8088A3'), E(60, 72, 36, 8, 'D9DDE9'), *P(60, 45, 54)]
cv['anh_trong_shop'] = shop + P(60, 47, 52)
cv['anh_tet'] = [B('C8202F'), R(0, 70, 120, 20, '9E1722'), S('M120 4Q96 10 84 26M104 9Q100 22 104 32M0 20Q14 22 22 34', WOOD2, 2.4), *blossom(84, 26), *blossom(97, 13, 1.2), *blossom(104, 32), *blossom(112, 20, .9), *blossom(22, 34), *blossom(10, 21, 1.2), R(8, 56, 15, 22, 'F04343', 1), C(15.5, 65, 4, MANGO), *P(60, 46, 54)]
cv['anh_hop_qua'] = [B(BLUSH), R(24, 52, 72, 32, PINK, 2), R(20, 46, 80, 10, 'A81C54', 2), F('M28 46q8 -12 16 -4q8 -10 16 0q8 -10 16 0q10 -8 16 4Z', WHITE), *P(60, 32, 50, 0, False), R(20, 54, 80, 30, PINK, 2), R(54, 54, 12, 30, MANGO), F('M60 62q-14 -12 -16 0q2 10 16 0q14 -12 16 0q-2 10 -16 0Z', 'E5A91F')]
cv['anh_bia'] = [B('F3C9A8'), *P(88, 48, 54), *lines(10, 26, 44, 2, WHITE, 11, 7), R(10, 54, 26, 9, LEAF, 4)]
cv['anh_don_nen'] = [B('E8EDEA'), R(0, 0, 60, 90, 'CDB79B'), R(4, 52, 16, 26, '7F9DB0', 1), R(22, 60, 13, 18, 'B5654A', 1), S('M8 30q10 -14 20 0t20 -4', '8A6B4F', 2), C(42, 20, 6, 'E3B23C'), R(0, 78, 60, 12, 'A98B68'), *P(60, 46, 56), S('M60 0V90', WHITE, 2.4)]
cv['anh_sang_net'] = [B('F2F6F0'), R(0, 0, 60, 90, '5E6A66'), *P(60, 46, 60), R(0, 0, 60, 90, '7314231D'), S('M60 0V90', WHITE, 2.4), C(60, 80, 5, WHITE), star(100, 20, 8), star(110, 34, 4)]
# Ảnh: có người mẫu
models('anh_mau_nu', studio)
models('anh_mau_nam', [B('DCE4EA'), F('M0 66Q60 74 120 66V90H0Z', 'C9D4DC')], hair='nam', tee='9DB6C9', legs='4B4238')
models('anh_dao_pho', street, legs='E8E0D0')
models('anh_ca_phe', cafe, at=(68, 52), front=[R(0, 74, 120, 16, '7E4A28'), R(20, 62, 14, 12, WHITE, 2), S('M34 65h3v5h-3', WHITE, 2), S('M24 58q-2 -4 1 -7M30 58q-2 -4 1 -7', WHITE, 1.3)])
models('anh_cong_so', office, at=(56, 52), hair='nam', tee='E9EEF1', front=[R(0, 78, 120, 12, WOOD), R(82, 62, 26, 16, '55636B', 2), R(78, 76, 34, 3, '39444A', 1)])
models('anh_soi_guong', mirror, phone=True)
models('anh_tap_chi', [B('D8432F'), R(0, 0, 54, 90, 'B93322'), R(8, 6, 104, 11, WHITE), R(8, 26, 22, 3, WHITE), R(8, 32, 16, 3, WHITE)], tee=NIGHT, legs=NIGHT)
models('anh_bien', beach, legs='F7F1DC', at=(50, 56))
models('anh_dang_day', [B('F3E1EC'), C(60, 48, 40, 'E8C6DA')], big=1.28, legs='5B4A7A')
models('anh_trung_nien', home, hair='bac', at=(56, 56), legs='6B5B4B')
models('anh_tu_chup', [B('CFE0D2'), *window(8, 8, 30, 34), R(88, 20, 26, 54, 'B98F66', 2), S('M6 18V6H18M102 6h12v12M114 72v12h-12M18 84H6V72', WHITE, 2.4)], phone=True, at=(58, 58))
# Ảnh: chỉ bàn tay
cv['anh_cam_tay'] = [B('F7E3D4'), *hand(60, 60), *P(60, 42, 56, 0, False), *grip(60, 65)]
cv['anh_mo_hop'] = [B('E3ECF8'), *P(60, 34, 42, 0, False), R(34, 48, 52, 34, WOOD), F('M34 48L18 38L30 30L44 48ZM86 48L102 38L90 30L76 48Z', WOOD2), R(54, 48, 12, 34, 'E8BE82'), *side(33, 62, 1), *side(87, 62, -1)]
cv['anh_dang_dung'] = [B('EAF1EC'), *table(58), *P(60, 46, 52), *side(36, 50, 1), *side(84, 46, -1)]
cv['anh_so_co'] = [B('DCF0F2'), *P(44, 46, 54), S('M14 16V76M10 16h8M10 76h8M10 46h6', NIGHT, 1.6), S('M100 92L96 62', SKIN, 17), E(95, 56, 13, 14, SKIN), S('M86 52V32M92 46V24M98 46V26M104 50V34M108 64L116 52', SKIN, 5.4)]
cv['anh_trao_khach'] = [B('F6EBD6'), *table(70), R(44, 32, 32, 36, LEAF, 2), S('M52 32q0 -11 8 -11t8 11', LEAF, 3), *P(60, 51, 24, 0, False), *side(42, 44, 1), *side(78, 56, -1)]
# Video: chỉ sản phẩm
cv['video_xoay'] = [B('E6E9F3'), E(60, 76, 32, 7, 'B9C0D6'), *P(60, 43, 54), *arrow('M26 62Q20 78 60 82Q98 80 96 64', (96, 62), -95)]
cv['video_gio'] = [B('F2EBDC'), *window(4, 8, 34, 48), S('M30 10H112', WOOD2, 3), S('M70 10v6', NIGHT, 1.8), *P(70, 48, 56, 9, False), S('M10 66q10 -7 20 0t18 -1M6 76q10 -6 18 0t16 -1', PINK, 2.4)]
cv['video_lo_lung'] = [B(SKY), E(60, 82, 22, 3.5, '3314231D'), E(20, 22, 12, 5, WHITE), *P(60, 42, 56, -6, False), *arrow('M102 66V30', (102, 28), -90)]
cv['video_bay_phang'] = [B('DCE9E2'), *P(60, 46, 54, 0, False), C(16, 20, 8, MANGO), R(94, 60, 16, 20, WHITE, 2), *arrow('M26 26L34 31', (36, 32), 30), *arrow('M92 62L84 58', (82, 57), 207), leaf(104, 32, 1)]
cv['video_can'] = [B(MINT), *P(56, 54, 130, 0, False), R(22, 24, 62, 42, '33FFFFFF'), S('M22 34V24H32M74 24h10v10M84 56v10H74M32 66H22V56', WHITE, 2.8), *arrow('M34 76H92', (94, 76), 0)]
cv['video_nang'] = [B('E9C78F'), F('M30 0H58L92 90H64ZM66 0H76L110 90H100Z', 'FFF0C7'), R(0, 72, 120, 18, '33FFFFFF'), *P(54, 46, 54), *arrow('M72 12H104', (106, 12), 0)]
cv['video_trong_shop'] = shop + P(60, 47, 46) + [S('M30 32V24H40M80 24h10v8M90 62v8H80M40 70H30V62', PINK, 2.6)]
cv['video_quang_cao'] = [B(MANGO), F('M0 90L60 20L120 90Z', 'FFD670'), *P(60, 46, 58, -8, False), S('M10 20L24 28M8 46H22M110 20L96 28M112 46H98', PINK, 3)]
cv['video_tu_gap'] = [B('E3ECF8'), *table(70, 'C9D8EC'), *P(34, 46, 44), R(78, 54, 30, 7, PINK, 2), R(78, 61, 30, 7, BLUSH, 2), *arrow('M56 32Q70 22 84 38', (86, 41), 62)]
# Video: có người mẫu
models('video_dao_pho', street, legs='E8E0D0', over=arrow('M14 84H44', (46, 84), 0))
models('video_san_dien', [B('23283B'), F('M44 30H76L112 90H8Z', '4A5273'), F('M20 0L50 60H4ZM100 0L70 60H116Z', '22FFFFFF')], tee='D9DDE9', legs='D9DDE9', at=(60, 54))
models('video_soi_guong', mirror)
models('video_xoay_nguoi', [B('F3E1EC')], at=(60, 52), legs='5B4A7A', over=arrow('M26 62Q24 80 60 82Q96 80 96 66', (96, 63), -95))
models('video_ca_phe', cafe, at=(68, 52), front=[R(0, 74, 120, 16, '7E4A28'), *[R(20, 62, 14, 12, WHITE, 2), S('M34 65h3v5h-3', WHITE, 2), S('M24 58q-2 -4 1 -7M30 58q-2 -4 1 -7', WHITE, 1.3)]])
models('video_cong_so', office, at=(56, 52), tee='E9EEF1', front=[R(0, 78, 120, 12, WOOD), R(82, 62, 26, 16, '55636B', 2), R(78, 76, 34, 3, '39444A', 1)])
models('video_tu_quay', home, phone=True, at=(54, 58), front=[C(12, 12, 4, 'E53935'), R(19, 9, 16, 6, WHITE, 3)])
models('video_bung_tay', [B('E1F3E9'), R(0, 0, 46, 90, 'C7D2CC')], at=(66, 56), over=[star(24, 24, 11), star(36, 42, 6), star(14, 46, 5), S('M24 62l-6 12M32 62l2 13', MANGO, 2.6)])
# Video: chỉ bàn tay
cv['video_mo_hop'] = [B('E3ECF8'), *P(60, 32, 40, 0, False), R(34, 50, 52, 32, WOOD), F('M34 50L18 40L30 32L44 50ZM86 50L102 40L90 32L76 50Z', WOOD2), R(54, 50, 12, 32, 'E8BE82'), *side(33, 64, 1), *side(87, 64, -1), *arrow('M104 30V10', (104, 8), -90)]
cv['video_vuot'] = [B('F7E3D4'), *P(64, 48, 84, 0, False), *side(52, 50, 1, 1.1), *arrow('M70 72H98', (100, 72), 0)]
cv['video_dua_len'] = [B('DCF0F2'), *P(60, 40, 58, -8, False), *side(38, 50, 1), *side(82, 50, -1), *arrow('M44 84Q60 76 78 82', (80, 83), 25)]
cv['video_gap_goi'] = [B('E1F3E9'), R(66, 34, 40, 46, LEAF, 2), S('M76 34q0 -13 10 -13t10 13', LEAF, 3), *P(40, 52, 36), *side(24, 58, 1), *arrow('M44 26Q60 12 76 24', (79, 27), 48)]
cv['video_dung_thu'] = [B('FBEBCB'), *table(58), *P(60, 46, 52), *side(36, 50, 1), *side(84, 46, -1)]
# Bài viết
cv['bai_facebook'] = [B('DDE8F7'), R(24, 8, 72, 90, WHITE, 4), C(33, 18, 5, LEAF), *lines(42, 14, 30, 2, 'C7D2CC', 5), *lines(30, 29, 60, 3), R(24, 48, 72, 34, MINT), *P(60, 65, 32, 0, False)]
cv['bai_caption'] = [B(BLUSH)] + sum([[R(18 + i * 6, 12 + i * 24, 78, 19, WHITE, 4), *lines(25 + i * 6, 17 + i * 24, 50, 2, 'C7D2CC', 5), S(f'M{82+i*6} {17+i*24}l-2 9M{87+i*6} {17+i*24}l-2 9M{79+i*6} {20+i*24}h9M{78+i*6} {23+i*24}h9', PINK, 1.4)] for i in range(3)], [])
cv['bai_tiktok'] = [B('D8F0EC')] + sum([[R(7 + i * 22, 20, 18, 34, NIGHT, 2), R(9 + i * 22, 23, 14, 28, c, 1), *lines(8 + i * 22, 60, 16, 3, '8FB0A6', 5, 2.2)] for i, c in enumerate([MANGO, BLUSH, WHITE, SKY, PINK])], []) + P(60, 37, 13, 0, False) + [F('M55 7l9 5l-9 5Z', PINK)]
cv['bai_mo_ta_san'] = [B('FFE8D6'), R(14, 8, 92, 90, WHITE, 4), R(20, 14, 38, 38, MINT, 2), *P(39, 33, 32, 0, False), *lines(64, 17, 36, 3, '9DB0A7', 6, 3), R(64, 37, 24, 7, PINK, 2), *lines(20, 60, 78, 4)]
cv['bai_zalo'] = [B('CFE3FA'), C(18, 24, 7, LEAF), *bubble(30, 12, 66, 34, WHITE), *lines(37, 20, 50, 3), *bubble(44, 58, 60, 18, '4A90E2', False), *lines(51, 64, 44, 2, WHITE, 5, 2.2)]
cv['bai_mo_dau'] = [B('FFF0C9')] + sum([[C(22, 14 + i * 13, 3.6, [PINK, LEAF, 'E5A91F', '28568F', PINK, LEAF][i]), R(31, 11.5 + i * 13, [70, 54, 64, 46, 72, 58][i], 5, WHITE, 2.5)] for i in range(6)], [])
cv['bai_tra_loi'] = [B('E1F3E9'), *bubble(12, 10, 58, 20, WHITE), *lines(19, 16, 40, 2, 'C7D2CC', 5), *bubble(46, 38, 62, 20, LEAF, False), *lines(53, 44, 44, 2, MINT, 5), *bubble(12, 66, 48, 20, WHITE), *lines(19, 72, 32, 2, 'C7D2CC', 5)]
cv['bai_che_dat'] = [B('F9DCD3'), *P(36, 56, 50), F('M66 46L80 34H106V58H80Z', MANGO), C(78, 46, 2.6, WHITE), S('M88 42h12M88 50h8', NIGHT, 2.4), *bubble(44, 6, 56, 20, WHITE), S('M56 16v.2M64 16v.2M72 16v.2', NIGHT, 4)]
cv['bai_livestream'] = [B('E8DDF5'), *phone(60, 6, 46, 90, 'F6EBD6'), *P(60, 52, 40), R(41, 11, 18, 8, 'E53935', 3), S('M45 15h10', WHITE, 2), *[F(f'M{x} {y}q-5 -6 -6 -1q0 4 6 7q6 -3 6 -7q-1 -5 -6 1Z', c) for x, y, c in [(95, 62, PINK), (102, 42, 'E9578F'), (92, 26, 'F29BBB')]], *bubble(4, 54, 28, 14, WHITE)]
cv['bai_story'] = [B('FFE4ED')] + sum([[R(7 + i * 22, 18, 18, 54, c, 3), *lines(10 + i * 22, 56, 12, 2, WHITE, 5, 2.4)] for i, c in enumerate([LEAF, PINK, 'E5A91F', '28568F', LEAF])], []) + P(60, 38, 17, 0, False)
cv['bai_quang_cao'] = [B('DCF0F2'), R(18, 10, 84, 72, WHITE, 4), R(18, 10, 84, 40, PINK, 4), *P(60, 30, 34, 0, False), *lines(25, 57, 42, 3, '9DB0A7', 6), R(74, 59, 22, 11, LEAF, 3)]
cv['bai_cham_anh'] = [B('E8EDEA'), R(28, 8, 64, 52, WHITE, 2), R(32, 12, 56, 44, SKY), *P(60, 35, 38, 0, False), *[star(30 + i * 15, 74, 7, MANGO if i < 4 else 'C7D2CC') for i in range(5)]]
cv['bai_khach_hop'] = [B('FFF0C9')] + sum([[C(x, 36, 9, SKIN), F(f'M{x-9} 34Q{x-9} 24 {x} 24Q{x+9} 24 {x+9} 34Q{x} 28 {x-9} 34Z', h), F(f'M{x-14} 74Q{x-14} 48 {x} 48Q{x+14} 48 {x+14} 74Z', c)] for x, c, h in [(24, PINK, HAIR), (96, '28568F', HAIR), (60, LEAF, 'A7A29C')]], []) + P(60, 66, 22, 0, False)

# Nhóm công cụ
cv['nhom_tien'] = [B('FFF0C9'), R(30, 12, 42, 66, NIGHT, 6), R(35, 18, 32, 14, MINT, 2), *[R(35 + c * 11, 38 + r * 12, 9, 9, PINK if (r, c) == (2, 2) else WHITE, 2) for r in range(3) for c in range(3)], *[E(92, 74 - i * 7, 15, 5, MANGO if i % 2 else 'E5A91F') for i in range(6)]]
cv['nhom_ke_hoach'] = [B('E1F3E9'), R(24, 16, 72, 62, WHITE, 5), R(24, 16, 72, 15, PINK, 5), R(24, 25, 72, 6, PINK), S('M40 11v10M80 11v10', NIGHT, 3), *[R(31 + c * 13, 37 + r * 13, 9, 9, MANGO if (r, c) in ((0, 2), (1, 4), (2, 1)) else 'E4E9E6', 2) for r in range(3) for c in range(5)]]
cv['nhom_kho'] = [B('E3ECF8'), R(10, 76, 100, 4, WOOD2), *box(40, 52, 38, 24), *box(82, 52, 34, 24), *box(58, 27, 34, 23)]
cv['nhom_ai'] = [B('E8DDF5'), *bubble(20, 16, 62, 34, WHITE), *lines(28, 25, 44, 3), *bubble(50, 56, 52, 18, '5A3E9B', False), star(96, 24, 11), star(108, 42, 6), star(16, 66, 6)]

if __name__ == '__main__':
    out = os.path.join(os.path.dirname(__file__), '../app/src/main/assets/content/scenes.json')
    json.dump(cv, open(out, 'w'), ensure_ascii=False, separators=(',', ':')); print(len(cv), 'tranh', os.path.getsize(out) // 1024, 'KB')
