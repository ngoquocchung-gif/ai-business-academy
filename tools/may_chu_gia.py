"""Máy chủ Gemini giả để thử app trên máy ảo: trả lời kiểm tra key và đóng vai Gemini Live. Chỉ bản .thu gọi tới đây."""
import base64, hashlib, json, math, re, socketserver, struct, time

def say(*a): print(*a, flush=True)
TONE = b''.join(struct.pack('<h', int(6000 * math.sin(i * 2 * math.pi * 440 / 24000))) for i in range(24000))

class H(socketserver.StreamRequestHandler):
    def handle(self):
        line = self.rfile.readline().decode(); head = {}
        while (h := self.rfile.readline().decode().strip()): k, v = h.split(':', 1); head[k.lower()] = v.strip()
        if head.get('upgrade', '').lower() == 'websocket': return self.live(head['sec-websocket-key'])
        ask = self.rfile.read(int(head.get('content-length', 0)))
        body = {'models': [{'name': 'models/gemini-3.8-flash'}]} if line.startswith('GET') else {'candidates': [{'content': {'parts': [{'text': 'chào'}]}, 'finishReason': 'STOP'}]}
        if b'inlineData' in ask:
            # Việc nhìn ảnh viết prompt: cố ý làm chậm để xem trợ lý có báo đúng là đang viết không.
            say('BẮT ĐẦU VIẾT'); time.sleep(25); say('VIẾT XONG')
            body['candidates'][0]['content']['parts'][0]['text'] = json.dumps({'prompt': 'Prompt viết từ ảnh', 'meaning': 'Một ảnh đẹp', 'tip': 'Chụp đủ sáng'})
        elif b'contents' in ask and len(ask) > 900:
            live = 'livestream' in ask.decode('utf-8', 'replace')
            body['candidates'][0]['content']['parts'][0]['text'] = ('Chào cả nhà, ai vừa vào cho em xin một tim nha!\n\nHôm nay em mặc thử áo sơ mi linen, vải thoáng mát, đi làm cả ngày vẫn dễ chịu.\n\nÁo có đủ size từ S đến XL. Chị nào chưa biết mặc size gì thì để lại chiều cao, cân nặng ở bình luận, em tư vấn ngay.' if live else
              'Trời nóng mà vẫn phải mặc sơ mi đi làm, chị em có thấy bí không?\n\nChiếc áo sơ mi linen này vải thoáng mát, mặc cả ngày ở văn phòng vẫn dễ chịu. Phối cùng quần ống rộng hay chân váy đều gọn gàng.\n\nCó đủ size S đến XL.\n\nNhắn cho shop chiều cao và cân nặng, mình tư vấn size vừa cho bạn nhé!')
        out = json.dumps(body).encode(); say('HTTP', line.split('?')[0].strip())
        self.wfile.write(b'HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nConnection: close\r\nContent-Length: %d\r\n\r\n' % len(out) + out)

    def frame(self, op, data):
        n = len(data); self.wfile.write(bytes([0x80 | op]) + (bytes([n]) if n < 126 else b'\x7e' + struct.pack('>H', n) if n < 65536 else b'\x7f' + struct.pack('>Q', n)) + data); self.wfile.flush()
    def send(self, m): self.frame(2, json.dumps(m, ensure_ascii=False).encode())
    def read(self):
        text = b''
        while True:
            a, b = self.rfile.read(2); n = b & 127
            if n == 126: n = struct.unpack('>H', self.rfile.read(2))[0]
            elif n == 127: n = struct.unpack('>Q', self.rfile.read(8))[0]
            mask = self.rfile.read(4); d = self.rfile.read(n); d = bytes(c ^ mask[i % 4] for i, c in enumerate(d)); op = a & 15
            if op == 8: self.frame(8, d); return None
            if op == 9: self.frame(10, d); continue
            if op == 10: continue
            text += d
            if a & 128: return json.loads(text)
    def talk(self, words):
        say('NÓI', words)
        for i in range(0, len(TONE), 9600): self.send({'serverContent': {'modelTurn': {'parts': [{'inlineData': {'mimeType': 'audio/pcm;rate=24000', 'data': base64.b64encode(TONE[i:i + 9600]).decode()}}]}}})
        self.send({'serverContent': {'outputTranscription': {'text': words}}}); self.send({'serverContent': {'turnComplete': True}})
    def call(self, name, args): self.send({'toolCall': {'functionCalls': [{'id': name, 'name': name, 'args': args}]}})

    def live(self, key):
        ok = base64.b64encode(hashlib.sha1((key + '258EAFA5-E914-47DA-95CA-C5AB0DC85B11').encode()).digest())
        self.wfile.write(b'HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ' + ok + b'\r\n\r\n')
        try:
            model = self.read()['setup']['model'].split('/')[1]
            if model == 'gemini-live-1':
                say('HẾT LƯỢT', model); self.frame(8, struct.pack('>H', 1011) + b'You exceeded your current quota'); return
            say('NỐI', model); self.send({'setupComplete': {}}); heard = 0; asked = False
            while (m := self.read()) is not None:
                r = m.get('realtimeInput', {})
                if 'text' in r:
                    say('TIN', r['text'][:90]); at = re.search(r'vừa mở màn hình ([^.:]+)', r['text'])
                    self.talk('Đang viết, anh chị chờ chút.' if 'CHƯA XONG' in r['text'] else 'Viết xong rồi ạ.' if 'TRẠNG THÁI: ĐÃ XONG' in r['text'] else f'Em thấy màn hình {at[1]} rồi.' if at else 'Chào anh chị, mình làm gì hôm nay?')
                elif 'audio' in r:
                    heard += len(base64.b64decode(r['audio']['data']))
                    # Nghe chừng 12 giây tiếng từ micro rồi giả như người dùng vừa nhờ việc.
                    if heard > 32000 * 12 and not asked:
                        asked = True; say('NGHE ĐỦ', heard); self.send({'serverContent': {'inputTranscription': {'text': 'khách chê đắt thì trả lời sao'}}}); self.call('tim_cong_cu', {'viec': 'khách chê đắt'})
                for f in m.get('toolResponse', {}).get('functionResponses', []):
                    got = f['response']['result']; say('KẾT QUẢ', f['name'], got[:200].replace('\n', ' | '))
                    if f['name'] == 'tim_cong_cu': self.call('mo_cong_cu', {'ma': re.search(r'mã (\S+):', got)[1]})
                    else: self.talk('Đã mở công cụ rồi, anh chị bấm nút dưới cùng nhé.')
            say('ĐÓNG')
        except (ValueError, ConnectionError, TypeError) as e: say('ĐỨT', repr(e))

class S(socketserver.ThreadingTCPServer): allow_reuse_address = True; daemon_threads = True
if __name__ == '__main__': S(('0.0.0.0', 8765), H).serve_forever()
