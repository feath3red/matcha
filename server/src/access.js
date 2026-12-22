// Verify the Access application token even when reached through the workers.dev URL.
let keys, issuer;
export const access = {
  async verify(token, env) {
    if (!/^[a-z0-9-]{1,63}$/.test(env.ACCESS_TEAM || "") || !env.ACCESS_AUD) return null;
    const { createRemoteJWKSet, jwtVerify } = await import("jose");
    const iss = "https://" + env.ACCESS_TEAM + ".cloudflareaccess.com";
    if (issuer !== iss) {
      keys = createRemoteJWKSet(new URL(iss + "/cdn-cgi/access/certs"));
      issuer = iss;
    }
    const { payload } = await jwtVerify(token, keys, {
      issuer: iss, audience: env.ACCESS_AUD, algorithms: ["RS256"],
      requiredClaims: ["exp", "iat", "email", "sub"],
    });
    return payload.type === "app" ? payload.email : null;
  },
};

export async function identity(request, env) {
  const token = request.headers.get("Cf-Access-Jwt-Assertion");
  if (!token) return null;
  const email = await access.verify(token, env).catch(() => null);
  if (typeof email !== "string" || !email.includes("@")) return null;
  for (const [role, address] of [["othergram", env.OTHERGRAM_EMAIL], ["velvet_gmd", env.VELVET_GMD_EMAIL]]) {
    if (address && address.trim().toLowerCase() === email.toLowerCase()) return role;
  }
  return null;
}
