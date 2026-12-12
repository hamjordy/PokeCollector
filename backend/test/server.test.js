import test from "node:test";
import assert from "node:assert/strict";
import { createHmac } from "node:crypto";
import { createPriceProxyServer, createHs256Verifier } from "../src/server.js";

const secret = "test-only-secret";
function tokenFor(payload = { sub: "user-1", aud: "pokecollector-api", exp: Math.floor(Date.now() / 1000) + 60 }) {
  const header = Buffer.from(JSON.stringify({ alg: "HS256", typ: "JWT" })).toString("base64url");
  const body = Buffer.from(JSON.stringify(payload)).toString("base64url");
  const signature = createHmac("sha256", secret).update(header + "." + body).digest("base64url");
  return header + "." + body + "." + signature;
}
const printing = {
  localPrintingId: "local-1", providerCardId: "provider-1", setId: "set-1",
  collectorNumber: "012/100", language: "ENGLISH", finish: "HOLO", edition: "UNLIMITED"
};

async function withServer(options, run) {
  const server = createPriceProxyServer(options);
  await new Promise(resolve => server.listen(0, "127.0.0.1", resolve));
  const address = server.address();
  try {
    await run("http://127.0.0.1:" + address.port);
  } finally {
    // Node's fetch keeps HTTP connections alive; close them so server.close()
    // cannot leave the test process waiting for idle keep-alive sockets.
    server.closeAllConnections();
    await new Promise((resolve, reject) =>
      server.close(error => error ? reject(error) : resolve())
    );
  }
}

test("health endpoint reports provider is not configured", async () => {
  await withServer({ verifyUserToken: async () => true, provider: null }, async base => {
    const response = await fetch(base + "/health");
    assert.equal(response.status, 200);
    assert.deepEqual(await response.json(), { status: "ok", pricing: "not_configured" });
  });
});

test("rejects requests without a valid user token", async () => {
  await withServer({ verifyUserToken: async token => token === "valid", provider: null }, async base => {
    const response = await fetch(base + "/v1/prices/lookup", { method: "POST", body: "{}" });
    assert.equal(response.status, 401);
  });
});

test("valid request returns unavailable rather than inventing a price", async () => {
  await withServer({ verifyUserToken: async token => token === "valid", provider: null }, async base => {
    const response = await fetch(base + "/v1/prices/lookup", {
      method: "POST", headers: { authorization: "Bearer valid", "content-type": "application/json" },
      body: JSON.stringify({ currency: "EUR", printings: [printing] })
    });
    assert.equal(response.status, 503);
    assert.deepEqual(await response.json(), { error: "provider_not_configured" });
  });
});

test("rejects malformed printing identity", async () => {
  await withServer({ verifyUserToken: async () => true, provider: null }, async base => {
    const response = await fetch(base + "/v1/prices/lookup", {
      method: "POST", headers: { authorization: "Bearer x", "content-type": "application/json" },
      body: JSON.stringify({ currency: "EUR", printings: [{ ...printing, language: "English" }] })
    });
    assert.equal(response.status, 400);
  });
});

test("rate limit is shared across refreshed tokens for the same user", async () => {
  let tokenVersion = 0;
  const verify = async token => {
    const payload = JSON.parse(Buffer.from(token.split(".")[1], "base64url").toString("utf8"));
    return payload.sub === "same-user" && payload.aud === "pokecollector-api" && payload.exp > Math.floor(Date.now() / 1000);
  };
  await withServer({ verifyUserToken: verify, provider: { lookup: async () => ({ quotes: [] }) } }, async base => {
    for (let i = 0; i < 30; i++) {
      const token = tokenFor({ sub: "same-user", aud: "pokecollector-api", exp: Math.floor(Date.now() / 1000) + 60 + tokenVersion++ });
      const response = await fetch(base + "/v1/prices/lookup", {
        method: "POST", headers: { authorization: "Bearer " + token, "content-type": "application/json" },
        body: JSON.stringify({ currency: "EUR", printings: [printing] })
      });
      assert.equal(response.status, 200);
    }
    const refreshedToken = tokenFor({ sub: "same-user", aud: "pokecollector-api", exp: Math.floor(Date.now() / 1000) + 600 });
    const limited = await fetch(base + "/v1/prices/lookup", {
      method: "POST", headers: { authorization: "Bearer " + refreshedToken, "content-type": "application/json" },
      body: JSON.stringify({ currency: "EUR", printings: [printing] })
    });
    assert.equal(limited.status, 429);
  });
});

test("HS256 verifier checks signature, audience and expiry", async () => {
  const verify = createHs256Verifier(secret);
  assert.equal(await verify(tokenFor()), true);
  assert.equal(await verify(tokenFor({ sub: "user-1", aud: "wrong", exp: Math.floor(Date.now() / 1000) + 60 })), false);
  assert.equal(await verify(tokenFor({ sub: "user-1", aud: "pokecollector-api", exp: 1 })), false);
  assert.equal(await verify("tampered.token.value"), false);
});
