import assert from "node:assert/strict";
import { beforeEach, test } from "node:test";
import server from "../src/index.js";

const TOKEN = "test-only-token-".repeat(3);
let env;

beforeEach(() => {
  const data = new Map();
  env = {
    ADMIN_TOKEN: TOKEN,
    STORE: {
      get: async (key) => (data.has(key) ? JSON.parse(data.get(key)) : null),
      put: async (key, value) => void data.set(key, value),
      delete: async (key) => void data.delete(key),
    },
  };
});

async function call(method, path, { token, body } = {}) {
  const response = await server.fetch(
    new Request(`https://matcha.test${path}`, {
      method,
      headers: token ? { Authorization: `Bearer ${token}` } : {},
      body: body === undefined ? undefined : JSON.stringify(body),
    }),
    env,
  );
  return { status: response.status, body: await response.json() };
}

const badge = { label: "Supporter", color: "#88B06A" };

test("admin calls need the right token", async () => {
  assert.equal((await call("PUT", "/v1/admin/badges/mia", { body: badge })).status, 401);
  assert.equal((await call("PUT", "/v1/admin/badges/mia", { body: badge, token: "othergram" })).status, 401);
  env.ADMIN_TOKEN = undefined;
  assert.equal((await call("PUT", "/v1/admin/badges/mia", { body: badge, token: "undefined" })).status, 401);
});

test("a badge can be given, read and removed", async () => {
  assert.equal((await call("PUT", "/v1/admin/badges/@Mia", { body: badge, token: TOKEN })).status, 200);
  assert.deepEqual((await call("GET", "/v1/badges?users=mia,leo")).body, { mia: badge });
  await call("DELETE", "/v1/admin/badges/mia", { token: TOKEN });
  assert.deepEqual((await call("GET", "/v1/badges?users=mia")).body, {});
});

test("bad input is refused", async () => {
  const put = (path, body) => call("PUT", path, { body, token: TOKEN });
  assert.equal((await put("/v1/admin/badges/mia", { ...badge, color: "red" })).status, 400);
  assert.equal((await put("/v1/admin/badges/mia", null)).status, 400);
  assert.equal((await put("/v1/admin/badges/%E0%A4%A", badge)).status, 400);
  assert.equal((await put("/v1/admin/config", { sponsorWords: "casino" })).status, 400);
  assert.equal((await call("GET", "/v1/badges")).status, 400);
});

test("config updates only what was sent", async () => {
  await call("PUT", "/v1/admin/config", { body: { announcement: "Привет" }, token: TOKEN });
  await call("PUT", "/v1/admin/config", { body: { sponsorWords: ["Промокод"] }, token: TOKEN });
  assert.deepEqual((await call("GET", "/v1/config")).body, { announcement: "Привет", sponsorWords: ["промокод"] });
});
