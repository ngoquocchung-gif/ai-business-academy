import test from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync } from 'node:crypto';
import worker, { signGrant, readGrant } from '../src/index.js';

const ec = generateKeyPairSync('ec', { namedCurve: 'P-256' }).privateKey.export({ type: 'pkcs8', format: 'pem' });
const rsa = generateKeyPairSync('rsa', { modulusLength: 2048 }).privateKey.export({ type: 'pkcs8', format: 'pem' });
const ID = '11111111-2222-3333-4444-555555555555';
const now = () => Math.floor(Date.now() / 1000);

function setup(google = {}) {
  const revoked = new Set(), rows = [];
  const stmt = (sql) => ({ sql, bind(...a) { this.a = a; return this; }, async first() { return revoked.has(this.a[0]) ? { 1: 1 } : null; }, async run() {} });
  const env = {
    PACKAGE_NAME: 'pkg', GOOGLE_SA_EMAIL: 'x', GOOGLE_SA_KEY: rsa, GRANT_PRIVATE_KEY: ec, RTDN_AUDIENCE: 'aud', RTDN_EMAIL: 'play@x',
    DB: { prepare: stmt, async batch(l) { for (const s of l) { if (s.sql.includes('INTO revoked')) revoked.add(s.a[0]); rows.push(s); } } },
    CONTENT: { async get(k) { return k === 'lessons/nm06.json' ? { body: '{"id":"nm06"}' } : null; } },
  };
  globalThis.fetch = async (u) => {
    u = String(u);
    if (u.includes('/token?') || u.endsWith('/token')) return Response.json({ access_token: 't', expires_in: 3600 });
    if (u.includes('tokeninfo')) return Response.json(u.endsWith('good') ? { aud: 'aud', email: 'play@x', email_verified: 'true' } : { aud: 'khac' });
    if (google.status) return new Response('', { status: google.status });
    return Response.json({ subscriptionState: google.state ?? 'SUBSCRIPTION_STATE_ACTIVE', lineItems: [{ productId: 'pro', expiryTime: new Date((now() + (google.left ?? 86400 * 20)) * 1000).toISOString(), offerDetails: { basePlanId: 'pro-nam' }, autoRenewingPlan: { autoRenewEnabled: true } }] });
  };
  return { env, rows };
}
const post = (env, p, b, h = {}) => worker.fetch(new Request('https://s' + p, { method: 'POST', body: JSON.stringify(b), headers: h }), env);
const get = (env, p, t) => worker.fetch(new Request('https://s' + p, { headers: t ? { authorization: `Bearer ${t}` } : {} }), env);
const buy = async (env) => (await post(env, '/v1/entitlement', { purchaseToken: 'T'.repeat(40), installId: ID })).json();

test('mua thành công thì nhận giấy quyền và đọc được bài PRO', async () => {
  const { env } = setup(); const r = await buy(env);
  assert.equal(r.active, true);
  const g = await readGrant(r.token, ec, now());
  assert.equal(g.sub, ID); assert.ok(g.exp <= now() + 72 * 3600);
  assert.equal((await get(env, '/v1/lessons/nm06', r.token)).status, 200);
});
test('không có giấy, giấy bị sửa, giấy hết hạn đều bị chặn', async () => {
  const { env } = setup(); const { token } = await buy(env);
  const [b, s] = token.split('.'); const c = JSON.parse(Buffer.from(b, 'base64url')); c.exp += 1e6;
  const fake = Buffer.from(JSON.stringify(c)).toString('base64url') + '.' + s;
  const old = await signGrant({ sub: ID, exp: now() - 1, th: 'x' }, ec);
  for (const t of [undefined, fake, old, 'abc']) assert.equal((await get(env, '/v1/lessons/nm06', t)).status, 403);
});
test('hết hạn, đang chờ, bị giữ hoặc Google không biết thì không cấp quyền', async () => {
  for (const g of [{ left: -5 }, { state: 'SUBSCRIPTION_STATE_PENDING' }, { state: 'SUBSCRIPTION_STATE_ON_HOLD' }, { state: 'SUBSCRIPTION_STATE_EXPIRED' }, { status: 404 }]) assert.equal((await buy(setup(g).env)).active, false);
});
test('đã hủy nhưng còn hạn vẫn dùng được', async () => assert.equal((await buy(setup({ state: 'SUBSCRIPTION_STATE_CANCELED' }).env)).active, true));
test('Google lỗi thì báo 503, không tước quyền', async () => assert.equal((await post(setup({ status: 500 }).env, '/v1/entitlement', { purchaseToken: 'T'.repeat(40), installId: ID })).status, 503));
test('hoàn tiền thì giấy đang giữ cũng mất hiệu lực', async () => {
  const { env } = setup(); const { token } = await buy(env);
  const data = Buffer.from(JSON.stringify({ packageName: 'pkg', voidedPurchaseNotification: { purchaseToken: 'T'.repeat(40) } })).toString('base64');
  assert.equal((await post(env, '/v1/rtdn', { message: { data, messageId: '1' } }, { authorization: 'Bearer bad' })).status, 403);
  assert.equal((await get(env, '/v1/lessons/nm06', token)).status, 200);
  assert.equal((await post(env, '/v1/rtdn', { message: { data, messageId: '1' } }, { authorization: 'Bearer good' })).status, 200);
  assert.equal((await get(env, '/v1/lessons/nm06', token)).status, 403);
});
test('số liệu chỉ nhận tên sự kiện cho phép và mã bài', async () => {
  const { env, rows } = setup();
  const r = await (await post(env, '/v1/events', { installId: ID, events: [{ name: 'lesson_done', detail: 'nm01', at: now() }, { name: 'lesson_done', detail: 'Áo sơ mi 289.000đ', at: now() }, { name: 'la', at: now() }] })).json();
  assert.equal(r.saved, 1); assert.equal(rows.length, 1);
});
