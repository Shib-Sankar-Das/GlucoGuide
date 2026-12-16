import assert from 'node:assert/strict';
import { beforeEach, test } from 'node:test';

import worker from '../src/index.js';

const PROJECT = 'demo-project';
const ALGORITHM = { name: 'RSASSA-PKCS1-v1_5', modulusLength: 2048, publicExponent: new Uint8Array([1, 0, 1]), hash: 'SHA-256' };
const keys = await crypto.subtle.generateKey(ALGORITHM, true, ['sign', 'verify']);
const otherKeys = await crypto.subtle.generateKey(ALGORITHM, true, ['sign', 'verify']);
const jwk = { ...await crypto.subtle.exportKey('jwk', keys.publicKey), kid: 'key' };

const JPEG = new Blob([new Uint8Array([0xff, 0xd8, 0xff, 0xe0])], { type: 'image/jpeg' });

let upstream;
let upstreamStatus;
let allowed;

beforeEach(() => {
  upstream = [];
  upstreamStatus = 200;
  allowed = true;
  globalThis.fetch = async (url, options) => {
    if (String(url).startsWith('https://www.googleapis.com/')) {
      return Response.json({ keys: [jwk] });
    }
    upstream.push({ url, options });
    return Response.json({ items: [] }, { status: upstreamStatus });
  };
});

const encode = (data) => Buffer.from(data).toString('base64url');

async function token(claims = {}, header = {}, signingKey = keys.privateKey) {
  const now = Math.floor(Date.now() / 1000);
  const content = [
    { alg: 'RS256', kid: 'key', ...header },
    { aud: PROJECT, iss: `https://securetoken.google.com/${PROJECT}`, sub: 'alice', iat: now, exp: now + 3600, email_verified: true, ...claims },
  ].map((part) => encode(JSON.stringify(part))).join('.');
  const signature = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', signingKey, new TextEncoder().encode(content));
  return `${content}.${encode(signature)}`;
}

async function scan({ authorization, image = JPEG, length = 1000, method = 'POST' } = {}) {
  const form = new FormData();
  form.append('image', image);
  const request = new Request('https://proxy.example/', {
    method,
    headers: { ...(authorization && { Authorization: authorization }), 'Content-Length': String(length) },
    body: method === 'POST' ? form : undefined,
  });
  return worker.fetch(request, {
    FIREBASE_PROJECT_ID: PROJECT,
    FOODVISOR_API_KEY: 'secret-key',
    RATE_LIMITER: { limit: async ({ key }) => ({ success: allowed && key === 'alice' }) },
  });
}

test('forwards an image with the key of the server', async () => {
  const response = await scan({ authorization: `Bearer ${await token()}` });
  assert.equal(response.status, 200);
  assert.equal(upstream.length, 1);
  assert.equal(upstream[0].options.headers.Authorization, 'Api-Key secret-key');
  assert.ok(!(await response.text()).includes('secret-key'));
});

test('rejects missing, forged, expired and foreign tokens', async () => {
  const unsigned = `${encode('{"alg":"none"}')}.${(await token()).split('.')[1]}.`;
  const tokens = [
    undefined,
    'Bearer invalid',
    `Bearer ${unsigned}`,
    `Bearer ${await token({}, {}, otherKeys.privateKey)}`,
    `Bearer ${await token({}, { alg: 'none' })}`,
    `Bearer ${await token({}, { alg: 'HS256' })}`,
    `Bearer ${await token({}, { kid: 'unknown' })}`,
    `Bearer ${await token({ exp: 1 })}`,
    `Bearer ${await token({ aud: 'other' })}`,
    `Bearer ${await token({ iss: 'https://securetoken.google.com/other' })}`,
    `Bearer ${await token({ email_verified: false })}`,
    `Bearer ${await token({ sub: '' })}`,
  ];
  for (const authorization of tokens) {
    assert.equal((await scan({ authorization })).status, 401);
  }
  assert.equal(upstream.length, 0);
});

test('limits requests per account', async () => {
  allowed = false;
  assert.equal((await scan({ authorization: `Bearer ${await token()}` })).status, 429);
  assert.equal(upstream.length, 0);
});

test('rejects anything but small JPEG images', async () => {
  const authorization = `Bearer ${await token()}`;
  const html = new Blob(['<script>alert(1)</script>'], { type: 'image/jpeg' });
  assert.equal((await scan({ authorization, image: html })).status, 400);
  assert.equal((await scan({ authorization, image: 'text' })).status, 400);
  assert.equal((await scan({ authorization, length: 50 * 1024 * 1024 })).status, 400);
  assert.equal((await scan({ authorization, length: 0 })).status, 400);
  assert.equal((await scan({ authorization, method: 'GET' })).status, 405);
  assert.equal(upstream.length, 0);
});

test('does not expose errors of the recognition service', async () => {
  upstreamStatus = 403;
  const response = await scan({ authorization: `Bearer ${await token()}` });
  assert.equal(response.status, 502);
  assert.deepEqual(await response.json(), { error: 'Analysis failed' });
});
