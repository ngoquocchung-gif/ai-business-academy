// Máy chủ Cloudflare Workers: xác minh thuê bao với Google Play, ký giấy quyền, phát nội dung PRO.
const enc = new TextEncoder();
const GRANT_SECONDS = 72 * 3600;
const ENTITLED = new Set(['SUBSCRIPTION_STATE_ACTIVE', 'SUBSCRIPTION_STATE_IN_GRACE_PERIOD', 'SUBSCRIPTION_STATE_CANCELED']);
const EVENTS = new Set(['app_open', 'onboarding_done', 'lesson_start', 'lesson_done', 'locked_view', 'pro_view']);
const KINDS = { 1: 'khoi_phuc', 2: 'gia_han', 3: 'huy', 4: 'mua_moi', 5: 'tam_giu', 6: 'an_han', 7: 'dang_ky_lai', 10: 'tam_dung', 12: 'thu_hoi', 13: 'het_han' };

const json = (data, status = 200, extra = {}) => new Response(JSON.stringify(data), { status, headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store', ...extra } });
const b64 = (b) => btoa(String.fromCharCode(...new Uint8Array(b)));
const b64u = (b) => b64(b).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
const un64 = (s) => Uint8Array.from(atob(s.replace(/-/g, '+').replace(/_/g, '/')), (c) => c.charCodeAt(0));
const hash = async (s) => [...new Uint8Array(await crypto.subtle.digest('SHA-256', enc.encode(s)))].map((x) => x.toString(16).padStart(2, '0')).join('');
const pem = (s) => un64(s.replace(/-----[^-]+-----/g, '').replace(/\\n|\s/g, ''));
const EC = { name: 'ECDSA', namedCurve: 'P-256' };
const SIGN = { name: 'ECDSA', hash: 'SHA-256' };

export async function signGrant(claims, privateKey) {
  const key = await crypto.subtle.importKey('pkcs8', pem(privateKey), EC, false, ['sign']);
  const body = b64u(enc.encode(JSON.stringify(claims)));
  return `${body}.${b64u(await crypto.subtle.sign(SIGN, key, enc.encode(body)))}`;
}

export async function readGrant(token, privateKey, now) {
  try {
    const [body, sig] = token.split('.');
    // Lấy phần công khai từ khóa riêng để chỉ phải giữ một bí mật.
    const jwk = await crypto.subtle.exportKey('jwk', await crypto.subtle.importKey('pkcs8', pem(privateKey), EC, true, ['sign']));
    const pub = await crypto.subtle.importKey('jwk', { kty: jwk.kty, crv: jwk.crv, x: jwk.x, y: jwk.y }, EC, false, ['verify']);
    if (!(await crypto.subtle.verify(SIGN, pub, un64(sig), enc.encode(body)))) return null;
    const claims = JSON.parse(new TextDecoder().decode(un64(body)));
    return claims.exp > now ? claims : null;
  } catch { return null; }
}

let cached = { token: '', until: 0 };
async function googleToken(env, now) {
  if (cached.until > now + 60) return cached.token;
  const head = b64u(enc.encode(JSON.stringify({ alg: 'RS256', typ: 'JWT' })));
  const body = b64u(enc.encode(JSON.stringify({ iss: env.GOOGLE_SA_EMAIL, scope: 'https://www.googleapis.com/auth/androidpublisher', aud: 'https://oauth2.googleapis.com/token', iat: now, exp: now + 3600 })));
  const key = await crypto.subtle.importKey('pkcs8', pem(env.GOOGLE_SA_KEY), { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['sign']);
  const jwt = `${head}.${body}.${b64u(await crypto.subtle.sign('RSASSA-PKCS1-v1_5', key, enc.encode(`${head}.${body}`)))}`;
  const r = await fetch('https://oauth2.googleapis.com/token', { method: 'POST', headers: { 'content-type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams({ grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer', assertion: jwt }) });
  if (!r.ok) throw new Error(`google token ${r.status}`);
  const d = await r.json();
  cached = { token: d.access_token, until: now + d.expires_in };
  return cached.token;
}

async function entitlement(req, env, now) {
  const { purchaseToken, installId } = await req.json().catch(() => ({}));
  if (typeof purchaseToken !== 'string' || purchaseToken.length < 20 || purchaseToken.length > 1000 || !/^[0-9a-f-]{36}$/.test(installId ?? '')) return json({ error: 'bad_request' }, 400);
  const r = await fetch(`https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${env.PACKAGE_NAME}/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`, { headers: { authorization: `Bearer ${await googleToken(env, now)}` } });
  if (r.status === 400 || r.status === 404 || r.status === 410) return json({ active: false, token: '' });
  if (!r.ok) return json({ error: 'google_unavailable' }, 503);
  const s = await r.json();
  const item = (s.lineItems ?? []).find((x) => x.productId === 'pro');
  const until = item ? Math.floor(Date.parse(item.expiryTime) / 1000) : 0;
  const th = await hash(purchaseToken);
  const revoked = await env.DB.prepare('SELECT 1 FROM revoked WHERE token_hash = ?').bind(th).first();
  if (!item || revoked || !ENTITLED.has(s.subscriptionState) || !(until > now)) return json({ active: false, state: s.subscriptionState, token: '' });
  const claims = { sub: installId, plan: item.offerDetails?.basePlanId ?? '', state: s.subscriptionState, exp: Math.min(until, now + GRANT_SECONDS), renews: item.autoRenewingPlan?.autoRenewEnabled === true, until, th };
  return json({ active: true, token: await signGrant(claims, env.GRANT_PRIVATE_KEY) });
}

async function pro(req, env, now, key) {
  const claims = await readGrant((req.headers.get('authorization') ?? '').replace(/^Bearer /, ''), env.GRANT_PRIVATE_KEY, now);
  if (!claims) return json({ error: 'pro_required' }, 403);
  if (await env.DB.prepare('SELECT 1 FROM revoked WHERE token_hash = ?').bind(claims.th).first()) return json({ error: 'pro_required' }, 403);
  const obj = await env.CONTENT.get(key);
  return obj ? new Response(obj.body, { headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'private, no-store' } }) : json({ error: 'not_found' }, 404);
}

async function events(req, env, now) {
  const raw = await req.text();
  if (raw.length > 40_000) return json({ error: 'too_large' }, 413);
  let d; try { d = JSON.parse(raw); } catch { return json({ error: 'bad_request' }, 400); }
  if (!/^[0-9a-f-]{36}$/.test(d.installId ?? '') || !Array.isArray(d.events)) return json({ error: 'bad_request' }, 400);
  // Chỉ nhận đúng tên sự kiện và mã bài, nên nội dung riêng tư không lọt vào đây được.
  const ok = d.events.slice(0, 100).filter((e) => EVENTS.has(e.name) && /^[a-z0-9_]{0,24}$/.test(e.detail ?? '') && Number.isInteger(e.at) && e.at <= now + 300 && e.at > now - 30 * 86400);
  if (ok.length) await env.DB.batch(ok.map((e) => env.DB.prepare('INSERT INTO event (install_id, name, detail, day, at) VALUES (?, ?, ?, ?, ?)').bind(d.installId, e.name, e.detail ?? '', Math.floor((e.at + 7 * 3600) / 86400), e.at)));
  return json({ saved: ok.length });
}

async function rtdn(req, env, now) {
  if (!env.RTDN_AUDIENCE || !env.RTDN_EMAIL) return json({ error: 'off' }, 404);
  const idToken = (req.headers.get('authorization') ?? '').replace(/^Bearer /, '');
  const r = await fetch(`https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(idToken)}`);
  const who = r.ok ? await r.json() : {};
  if (who.aud !== env.RTDN_AUDIENCE || who.email !== env.RTDN_EMAIL || who.email_verified !== 'true') return json({ error: 'forbidden' }, 403);
  const { message } = await req.json();
  const note = JSON.parse(new TextDecoder().decode(un64(message.data)));
  if (note.packageName !== env.PACKAGE_NAME) return json({ ok: true });
  const sub = note.subscriptionNotification;
  const token = sub?.purchaseToken ?? note.voidedPurchaseNotification?.purchaseToken;
  if (!token) return json({ ok: true });
  const th = await hash(token);
  const kind = sub ? KINDS[sub.notificationType] ?? `loai_${sub.notificationType}` : 'hoan_tien';
  const run = [env.DB.prepare('INSERT OR IGNORE INTO subscription_event (message_id, token_hash, kind, at) VALUES (?, ?, ?, ?)').bind(message.messageId, th, kind, now)];
  if (kind === 'thu_hoi' || kind === 'hoan_tien') run.push(env.DB.prepare('INSERT OR IGNORE INTO revoked (token_hash, at) VALUES (?, ?)').bind(th, now));
  await env.DB.batch(run);
  return json({ ok: true });
}

export default {
  async fetch(req, env) {
    const now = Math.floor(Date.now() / 1000);
    const { pathname: p } = new URL(req.url);
    try {
      if (req.method === 'GET' && p === '/v1/catalog') {
        const obj = await env.CONTENT.get('catalog.json');
        return obj ? new Response(obj.body, { headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'public, max-age=300' } }) : json({ error: 'not_found' }, 404);
      }
      const l = p.match(/^\/v1\/lessons\/([a-z0-9_]{1,24})$/);
      if (req.method === 'GET' && l) return await pro(req, env, now, `lessons/${l[1]}.json`);
      if (req.method === 'GET' && p === '/v1/prompts') return await pro(req, env, now, 'prompts.json');
      if (req.method === 'POST' && p === '/v1/entitlement') return await entitlement(req, env, now);
      if (req.method === 'POST' && p === '/v1/events') return await events(req, env, now);
      if (req.method === 'POST' && p === '/v1/rtdn') return await rtdn(req, env, now);
      return json({ error: 'not_found' }, 404);
    } catch (e) { console.error(p, e.message); return json({ error: 'server' }, 500); }
  },
  // Xóa số liệu cũ hơn 400 ngày.
  async scheduled(_event, env) { await env.DB.prepare('DELETE FROM event WHERE day < ?').bind(Math.floor(Date.now() / 86400000) - 400).run(); },
};
