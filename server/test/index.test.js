import assert from "node:assert/strict";
import { beforeEach, test } from "node:test";
import {access} from "../src/access.js";
import server from "../src/index.js";

const TOKEN = "test-only-token-".repeat(3);
let env;

beforeEach(() => {
  const data = new Map(), metadata = new Map();
  const limiter = {limit:async()=>({success:true})};
  access.verify = async token => token === TOKEN ? "first@example.org" : token === "second" ? "second@example.org" : null;
  env = {
    OTHERGRAM_EMAIL:"first@example.org", VELVET_GMD_EMAIL:"second@example.org",
    READS:limiter, ADMIN:limiter, WRITES:limiter, ORIGIN:limiter,
    STORE: {
      get: async (key) => (data.has(key) ? JSON.parse(data.get(key)) : null),
      put: async (key, value, options) => {data.set(key,value);metadata.set(key,options?.metadata)},
      list: async ({prefix})=>({keys:[...data.keys()].filter(k=>k.startsWith(prefix)).map(name=>({name,metadata:metadata.get(name)}))}),
      delete: async (key) => void data.delete(key),
    },
  };
});

async function call(method, path, { token, body } = {}) {
  const response = await server.fetch(
    new Request(`https://matcha.test${path}`, {
      method,
      headers: token ? { "Cf-Access-Jwt-Assertion":token, Origin:"https://matcha.test" } : {},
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
  env.OTHERGRAM_EMAIL = undefined;
  assert.equal((await call("PUT", "/v1/admin/badges/mia", { body: badge, token: TOKEN })).status, 401);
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

test("both verified identities can publish and revoke, arbitrary SVG is refused", async () => {
  const url = "/v1/admin/badges/@Alice";
  const body = {...badge,icon:"star"};
  assert.equal((await call("PUT",url,{token:"second",body})).status,200);
  assert.deepEqual((await call("GET","/v1/directory")).body,{alice:body});
  assert.equal((await call("PUT",url,{token:TOKEN,body:{...body,icon:"<script>"}})).status,400);
  assert.equal((await call("DELETE",url,{token:TOKEN})).status,200);
  assert.deepEqual((await call("GET","/v1/directory")).body,{});
});

test("admin UI and cross-origin writes are protected",async()=>{
  assert.equal((await call("GET","/admin")).status,401);
  const headers={"Cf-Access-Jwt-Assertion":"second",Origin:"https://other.test"};
  const panel=await server.fetch(new Request("https://matcha.test/admin",{headers}),env);
  assert.match(await panel.text(),/@velvet_gmd/);
  const request=new Request("https://matcha.test/v1/admin/badges/joe",{headers,method:"DELETE"});
  assert.equal((await server.fetch(request,env)).status,403);
});

test("limits reject requests before database operations",async()=>{
  const deny={limit:async()=>({success:false})};
  env.STORE=null;
  env.READS=deny;
  assert.equal((await call("GET","/v1/directory")).status,429);
  env.WRITES=deny;
  assert.equal((await call("DELETE","/v1/admin/badges/joe",{token:TOKEN})).status,429);
  env.ADMIN=deny;
  const r=await server.fetch(new Request("https://matcha.test/admin"),env);
  assert.equal(r.status,429);
  assert.equal(r.headers.get("Retry-After"),"60");
});

test("size and validation limits",async()=>{
  const put=body=>call("PUT","/v1/admin/badges/joe",{token:TOKEN,body});
  assert.equal((await put({...badge,label:"a".repeat(21000)})).status,413);
  assert.equal((await put({...badge,label:"a\u202eb"})).status,400);
});
