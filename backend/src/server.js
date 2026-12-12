import { createServer } from "node:http";
import { createHmac, timingSafeEqual } from "node:crypto";
import { pathToFileURL } from "node:url";

const MAX_BODY_BYTES = 64 * 1024;
const MAX_PRINTINGS = 50;
const ALLOWED_CURRENCIES = new Set(["EUR", "USD", "GBP", "JPY"]);

function sendJson(res, status, body, extraHeaders = {}) {
  res.writeHead(status, { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", ...extraHeaders });
  res.end(JSON.stringify(body));
}

function safeEqual(a, b) {
  const left = Buffer.from(a);
  const right = Buffer.from(b);
  return left.length === right.length && timingSafeEqual(left, right);
}

/** Minimal HS256 verifier. Tokens are issued by a separate trusted auth flow. */
export function createHs256Verifier(secret, audience = "pokecollector-api") {
  return async (token) => {
    if (!secret || typeof token !== "string") return false;
    const parts = token.split(".");
    if (parts.length !== 3) return false;
    const [headerPart, payloadPart, signature] = parts;
    let header;
    let payload;
    try {
      header = JSON.parse(Buffer.from(headerPart, "base64url").toString("utf8"));
      payload = JSON.parse(Buffer.from(payloadPart, "base64url").toString("utf8"));
    } catch { return false; }
    if (header.alg !== "HS256" || header.typ !== "JWT") return false;
    const expected = createHmac("sha256", secret).update(headerPart + "." + payloadPart).digest("base64url");
    if (!safeEqual(signature, expected)) return false;
    const now = Math.floor(Date.now() / 1000);
    return typeof payload.sub === "string" && payload.sub.length > 0
      && payload.aud === audience && Number.isFinite(payload.exp) && payload.exp > now;
  };
}

async function readJson(req) {
  let size = 0;
  const chunks = [];
  for await (const chunk of req) {
    size += chunk.length;
    if (size > MAX_BODY_BYTES) throw Object.assign(new Error("Body too large"), { status: 413 });
    chunks.push(chunk);
  }
  try { return JSON.parse(Buffer.concat(chunks).toString("utf8")); }
  catch { throw Object.assign(new Error("Malformed JSON"), { status: 400 }); }
}

function validPrinting(p) {
  return p && typeof p === "object"
    && typeof p.localPrintingId === "string" && p.localPrintingId.length > 0 && p.localPrintingId.length <= 128
    && typeof p.providerCardId === "string" && p.providerCardId.length > 0 && p.providerCardId.length <= 128
    && typeof p.setId === "string" && p.setId.length > 0 && p.setId.length <= 128
    && typeof p.collectorNumber === "string" && p.collectorNumber.length > 0 && p.collectorNumber.length <= 32
    && typeof p.language === "string" && /^[A-Z_]{2,40}$/.test(p.language)
    && typeof p.finish === "string" && /^[A-Z_]{2,40}$/.test(p.finish)
    && typeof p.edition === "string" && /^[A-Z_]{2,40}$/.test(p.edition);
}

export function createPriceProxyServer({ verifyUserToken, provider }) {
  const buckets = new Map();
  return createServer(async (req, res) => {
    const url = new URL(req.url ?? "/", "http://localhost");
    if (req.method === "GET" && url.pathname === "/health") {
      return sendJson(res, 200, { status: "ok", pricing: provider ? "configured" : "not_configured" });
    }
    if (req.method !== "POST" || url.pathname !== "/v1/prices/lookup") {
      return sendJson(res, 404, { error: "not_found" });
    }
    const auth = req.headers.authorization ?? "";
    const token = auth.startsWith("Bearer ") ? auth.slice(7) : "";
    if (!await verifyUserToken(token)) return sendJson(res, 401, { error: "unauthorized" });

    // Rate-limit by the verified JWT subject, not by token bytes: a user can
    // refresh a valid token and must not receive a fresh quota each time.
    // The verifier is the trust boundary. Decode the subject defensively for
    // quota grouping; test doubles or alternate verifiers may accept opaque tokens.
    let subject = token.slice(0, 24);
    try {
      const payloadPart = token.split(".")[1];
      if (payloadPart) {
        const payload = JSON.parse(Buffer.from(payloadPart, "base64url").toString("utf8"));
        if (typeof payload.sub === "string" && payload.sub.length > 0) subject = payload.sub;
      }
    } catch {
      // Keep the opaque-token fallback; verification has already succeeded.
    }
    const now = Date.now();
    if (buckets.size > 1_000) {
      for (const [key, value] of buckets) {
        if (now - value.start >= 60_000) buckets.delete(key);
      }
    }
    if (!buckets.has(subject) && buckets.size >= 10_000) {
      return sendJson(res, 503, { error: "rate_limiter_busy" });
    }
    const bucket = buckets.get(subject) ?? { start: now, count: 0 };
    if (now - bucket.start >= 60_000) { bucket.start = now; bucket.count = 0; }
    bucket.count += 1;
    buckets.set(subject, bucket);
    if (bucket.count > 30) return sendJson(res, 429, { error: "rate_limited" }, { "retry-after": "60" });

    let body;
    try { body = await readJson(req); }
    catch (error) { return sendJson(res, error.status ?? 400, { error: error.status === 413 ? "payload_too_large" : "invalid_json" }); }
    if (!body || !ALLOWED_CURRENCIES.has(body.currency) || !Array.isArray(body.printings)
      || body.printings.length < 1 || body.printings.length > MAX_PRINTINGS
      || !body.printings.every(validPrinting)) {
      return sendJson(res, 400, { error: "invalid_request" });
    }
    if (!provider) return sendJson(res, 503, { error: "provider_not_configured" });
    try {
      const result = await provider.lookup(body.printings, body.currency);
      return sendJson(res, 200, result);
    } catch {
      return sendJson(res, 502, { error: "provider_unavailable" });
    }
  });
}

// Only start the HTTP listener when this file is executed directly.
// Test runners import this module and must never start a second server.
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const secret = process.env.APP_JWT_SECRET;
  const port = Number(process.env.PORT ?? 8787);
  const verifyUserToken = createHs256Verifier(secret);
  const server = createPriceProxyServer({ verifyUserToken, provider: null });
  server.listen(port, "0.0.0.0", () => {
    console.log("PokéCollector price proxy listening on " + port);
  });
}
