/**
 * Forwards food images from the app to Foodvisor, so that the API key stays on the server.
 * Only accepts JPEG images from verified GlucoGuide accounts and limits the requests per account.
 */
const FOODVISOR_URL = 'https://vision.foodvisor.io/api/1.0/en/analysis/';
const KEYS_URL = 'https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com';
const MAX_BYTES = 5 * 1024 * 1024;
const TIMEOUT_IN_MILLIS = 30_000;

export default {
  async fetch(request, env) {
    if (request.method !== 'POST') {
      return error(405, 'Method not allowed');
    }

    const uid = await authenticate(request, env.FIREBASE_PROJECT_ID);
    if (!uid) {
      return error(401, 'Unauthorized');
    }
    const { success } = await env.RATE_LIMITER.limit({ key: uid });
    if (!success) {
      return error(429, 'Too many requests');
    }

    const image = await readImage(request);
    if (!image) {
      return error(400, 'Expected a JPEG image of up to 5 MB');
    }

    const body = new FormData();
    body.append('image', image, 'food.jpg');
    try {
      const response = await fetch(FOODVISOR_URL, {
        method: 'POST',
        headers: { Authorization: `Api-Key ${env.FOODVISOR_API_KEY}` },
        body,
        redirect: 'manual',
        signal: AbortSignal.timeout(TIMEOUT_IN_MILLIS),
      });
      if (response.ok) {
        return Response.json(await response.json(), { headers: { 'Cache-Control': 'no-store' } });
      }
      console.error('Foodvisor responded with', response.status);
    } catch (exception) {
      console.error('Foodvisor request failed:', exception.name);
    }
    return error(502, 'Analysis failed');
  },
};

function error(status, message) {
  return Response.json({ error: message }, { status });
}

async function readImage(request) {
  const length = Number(request.headers.get('Content-Length'));
  if (!(length > 0 && length <= MAX_BYTES)) {
    return null;
  }
  try {
    const image = (await request.formData()).get('image');
    if (!(image instanceof Blob)) {
      return null;
    }
    // The declared type is up to the client, the signature of the file is not
    const [first, second, third] = new Uint8Array(await image.slice(0, 3).arrayBuffer());
    return first === 0xff && second === 0xd8 && third === 0xff
      ? new Blob([image], { type: 'image/jpeg' })
      : null;
  } catch {
    return null;
  }
}

/** Returns the id of the account, or null if the Firebase ID token is missing or invalid. */
async function authenticate(request, projectId) {
  const token = request.headers.get('Authorization')?.match(/^Bearer ([\w-]+)\.([\w-]+)\.([\w-]+)$/);
  if (!token) {
    return null;
  }
  try {
    const [, encodedHeader, encodedPayload, encodedSignature] = token;
    const header = JSON.parse(decode(encodedHeader));
    const payload = JSON.parse(decode(encodedPayload));

    const now = Date.now() / 1000;
    const isValid = header.alg === 'RS256'
      && payload.aud === projectId
      && payload.iss === `https://securetoken.google.com/${projectId}`
      && payload.exp > now
      && payload.iat <= now + 60
      && payload.email_verified === true
      && typeof payload.sub === 'string'
      && payload.sub.length > 0;
    if (!isValid) {
      return null;
    }

    const response = await fetch(KEYS_URL, { cf: { cacheEverything: true, cacheTtl: 3600 } });
    const jwk = (await response.json()).keys.find((key) => key.kid === header.kid);
    if (!jwk) {
      return null;
    }
    const algorithm = { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' };
    const key = await crypto.subtle.importKey('jwk', jwk, algorithm, false, ['verify']);
    const isSigned = await crypto.subtle.verify(
      algorithm,
      key,
      Uint8Array.from(decode(encodedSignature), (character) => character.charCodeAt(0)),
      new TextEncoder().encode(`${encodedHeader}.${encodedPayload}`),
    );
    return isSigned ? payload.sub : null;
  } catch {
    return null;
  }
}

function decode(base64Url) {
  return atob(base64Url.replace(/-/g, '+').replace(/_/g, '/'));
}
