// MaTcha server: badges, announcements and the shared ad keyword list.
// Admin calls need the ADMIN_TOKEN secret. A username alone never grants access.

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

const digest = async (text) =>
  new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text)));

async function isAdmin(request, env) {
  if (typeof env.ADMIN_TOKEN !== "string" || env.ADMIN_TOKEN.length < 32) return false;
  const sent = (request.headers.get("Authorization") ?? "").replace(/^Bearer /, "");
  const [a, b] = await Promise.all([digest(sent), digest(env.ADMIN_TOKEN)]);
  return a.reduce((difference, byte, i) => difference | (byte ^ b[i]), 0) === 0;
}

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
  const raw = await request.text();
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
  if (!(await isAdmin(request, env))) throw new HttpError(401, "Admin token required");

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
      await env.STORE.put(`badge:${user}`, JSON.stringify(saved));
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

async function route(request, env) {
  const url = new URL(request.url);
  if (url.pathname.startsWith("/v1/admin/")) return admin(request, env, url.pathname);
  if (request.method !== "GET") throw new HttpError(405, "Method not allowed");

  if (url.pathname === "/v1/config") return json(await readConfig(env), 200, "public, max-age=300");

  if (url.pathname === "/v1/badges") {
    const names = (url.searchParams.get("users") ?? "").split(",").filter(Boolean);
    if (names.length === 0 || names.length > 50) throw new HttpError(400, "Send 1 to 50 users");
    const users = [...new Set(names.map(userName))];
    const badges = await Promise.all(users.map((user) => env.STORE.get(`badge:${user}`, "json")));
    return json(Object.fromEntries(users.map((user, i) => [user, badges[i]]).filter(([, badge]) => badge)));
  }
  throw new HttpError(404, "Not found");
}

export default {
  async fetch(request, env) {
    try {
      return await route(request, env);
    } catch (error) {
      if (error instanceof HttpError) return json({ error: error.message }, error.status);
      console.error(error);
      return json({ error: "Server error" }, 500);
    }
  },
};
