import { identity } from "./access.js";
import { panel } from "./panel.js";

const USER = /^[a-z0-9_.]{2,24}$/;
const COLOR = /^#[0-9a-f]{6}$/i;
const MAX_BODY = 20_000;

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

const json = (body, status = 200, cache = "no-store") =>
  Response.json(body, { status, headers: { "Cache-Control": cache } });

function userName(raw) {
  const user = raw.trim().replace(/^@/, "").toLowerCase();
  if (!USER.test(user)) throw new HttpError(400, "Invalid username");
  return user;
}

function text(value, max, name) {
  if (typeof value !== "string" || value.trim() === "" || value.length > max) {
    throw new HttpError(400, `${name} must be 1 to ${max} characters`);
  }
  return value.trim();
}

async function body(request) {
  let raw = "";
  const reader = request.body?.getReader();
  if (!reader) throw new HttpError(400, "Missing JSON");
  const decoder = new TextDecoder();
  let size = 0;
  while (true) {
    const { value, done } = await reader.read();
    if (done) break;
    size += value.byteLength;
    if (size > MAX_BODY) {
      await reader.cancel();
      throw new HttpError(413, "Request is too large");
    }
    raw += decoder.decode(value, {stream:true});
  }
  raw += decoder.decode();
  if (raw.length > MAX_BODY) throw new HttpError(413, "Request is too large");
  let data;
  try {
    data = JSON.parse(raw);
  } catch {
    throw new HttpError(400, "Body must be JSON");
  }
  if (data === null || typeof data !== "object" || Array.isArray(data)) {
    throw new HttpError(400, "Body must be a JSON object");
  }
  return data;
}

const readConfig = async (env) =>
  (await env.STORE.get("config", "json")) ?? { announcement: null, sponsorWords: [] };

async function admin(request, env, path) {
  const role = await identity(request, env);
  if (!role) throw new HttpError(401, "Cloudflare Access required");
  if (path === "/admin" && request.method === "GET") return new Response(panel(role), {
    headers: {
      "Content-Type":"text/html; charset=utf-8", "Cache-Control":"private, no-store",
      "Content-Security-Policy":"default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'",
      "Referrer-Policy":"no-referrer", "X-Content-Type-Options":"nosniff",
    },
  });
  if (request.headers.get("Origin") !== new URL(request.url).origin) throw new HttpError(403, "Wrong origin");
  if (!(await env.WRITES.limit({key:role})).success) return limited();

  const badge = path.match(/^\/v1\/admin\/badges\/([^/]+)$/);
  if (badge) {
    let name;
    try {
      name = decodeURIComponent(badge[1]);
    } catch {
      throw new HttpError(400, "Invalid username");
    }
    const user = userName(name);
    if (request.method === "DELETE") {
      await env.STORE.delete(`badge:${user}`);
      return json({ user, badge: null });
    }
    if (request.method === "PUT") {
      const data = await body(request);
      const saved = { label: text(data.label, 24, "label"), color: text(data.color, 7, "color") };
      if (!COLOR.test(saved.color)) throw new HttpError(400, "color must look like #88B06A");
      if (/[\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069]/u.test(saved.label)) throw new HttpError(400, "Invalid label");
      if ("icon" in data) {
        if (!["leaf", "gem", "star"].includes(data.icon)) throw new HttpError(400, "Invalid icon");
        saved.icon = data.icon;
      }
      const existing = await env.STORE.list({prefix:"badge:", limit:1000});
      if (existing.keys.length >= 1000 && !existing.keys.some(k => k.name === "badge:" + user))
        throw new HttpError(409, "Directory full");
      await env.STORE.put("badge:" + user, JSON.stringify(saved), {metadata:saved});
      return json({ user, badge: saved });
    }
  }

  if (path === "/v1/admin/config" && request.method === "PUT") {
    const data = await body(request);
    const config = await readConfig(env);
    if ("announcement" in data) {
      config.announcement = data.announcement === null ? null : text(data.announcement, 500, "announcement");
    }
    if ("sponsorWords" in data) {
      if (!Array.isArray(data.sponsorWords) || data.sponsorWords.length > 200) {
        throw new HttpError(400, "sponsorWords must be a list of up to 200 words");
      }
      config.sponsorWords = data.sponsorWords.map((word) => text(word, 60, "word").toLowerCase());
    }
    await env.STORE.put("config", JSON.stringify(config));
    return json(config);
  }
  throw new HttpError(404, "Not found");
}

const limited = () => Response.json({error:"Too many requests"}, {
  status:429, headers:{"Retry-After":"60","Cache-Control":"no-store"},
});

async function route(request, env, ctx) {
  const url = new URL(request.url);
  const privileged = url.pathname === "/admin" || url.pathname.startsWith("/v1/admin/");
  const key = request.headers.get("CF-Connecting-IP") || "unknown";
  if (!(await (privileged ? env.ADMIN : env.READS).limit({key})).success) return limited();
  if (privileged) return admin(request, env, url.pathname);
  if (request.method !== "GET") throw new HttpError(405, "Method not allowed");

  if (url.pathname === "/v1/directory") {
    const cache = globalThis.caches?.default;
    const cacheKey = new Request(url.origin + "/v1/directory");
    const hit = await cache?.match(cacheKey);
    if (hit) return hit;
    if (!(await env.ORIGIN.limit({key:"directory"})).success) return limited();
    const {keys} = await env.STORE.list({prefix:"badge:", limit:1000});
    const entries = keys.filter(k => k.metadata).map(k => [k.name.slice(6), k.metadata]);
    const response = json(Object.fromEntries(entries), 200, "public, max-age=300");
    if (cache && ctx) ctx.waitUntil(cache.put(cacheKey, response.clone()));
    return response;
  }
  if (!(await env.ORIGIN.limit({key:"public"})).success) return limited();

  if (url.pathname === "/v1/config") return json(await readConfig(env), 200, "public, max-age=300");

  if (url.pathname === "/v1/badges") {
    const names = (url.searchParams.get("users") ?? "").split(",").filter(Boolean);
    if (names.length === 0 || names.length > 10) throw new HttpError(400, "Send 1 to 10 users");
    const users = [...new Set(names.map(userName))];
    const badges = await Promise.all(users.map((user) => env.STORE.get(`badge:${user}`, "json")));
    return json(Object.fromEntries(users.map((user, i) => [user, badges[i]]).filter(([, badge]) => badge)));
  }
  throw new HttpError(404, "Not found");
}

export default {
  async fetch(request, env, ctx) {
    try {
      return await route(request, env, ctx);
    } catch (error) {
      if (error instanceof HttpError) return json({ error: error.message }, error.status);
      console.error(error);
      return json({ error: "Server error" }, 500);
    }
  },
};
