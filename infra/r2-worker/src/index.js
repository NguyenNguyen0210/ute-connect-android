/**
 * UTE Connect — Cloudflare Worker Proxy for Cloudflare R2 (Free Tier)
 *
 * Endpoints:
 *   POST   /upload?folder=avatars|posts&filename=xxx.jpg   (requires header X-API-Key)
 *   GET    /files/<key>                                    (public image delivery with cache)
 *   DELETE /files/<key>                                    (requires header X-API-Key)
 *
 * Set secret UPLOAD_API_KEY via: `npx wrangler secret put UPLOAD_API_KEY`
 */

const ALLOWED_FOLDERS = new Set(["avatars", "posts"]);
const MAX_BYTES = 10 * 1024 * 1024; // 10 MB

function jsonResponse(payload, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
    },
  });
}

function sanitizeSegment(value, fallback) {
  const cleaned = (value || "").replace(/[^a-zA-Z0-9._-]/g, "");
  return cleaned.length > 0 ? cleaned : fallback;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    // CORS preflight
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
          "Access-Control-Allow-Headers": "Content-Type, X-API-Key",
        },
      });
    }

    // 1. Public image serving: GET /files/<key>
    if (request.method === "GET" && url.pathname.startsWith("/files/")) {
      const key = decodeURIComponent(url.pathname.slice("/files/".length));
      if (!key) {
        return jsonResponse({ error: "Missing file key" }, 400);
      }
      const object = await env.UTE_BUCKET.get(key);
      if (!object) {
        return jsonResponse({ error: "Not found" }, 404);
      }
      const headers = new Headers();
      object.writeHttpMetadata(headers);
      headers.set("etag", object.httpEtag);
      headers.set("Cache-Control", "public, max-age=31536000, immutable");
      headers.set("Access-Control-Allow-Origin", "*");
      return new Response(object.body, { headers });
    }

    // Validate shared API key for write/delete operations
    if (env.UPLOAD_API_KEY) {
      const providedKey = request.headers.get("X-API-Key") || "";
      if (providedKey !== env.UPLOAD_API_KEY) {
        return jsonResponse({ error: "Unauthorized" }, 401);
      }
    }

    // 2. Upload image: POST /upload?folder=avatars|posts&filename=xxx.jpg
    if (request.method === "POST" && url.pathname === "/upload") {
      const folder = url.searchParams.get("folder") || "posts";
      if (!ALLOWED_FOLDERS.has(folder)) {
        return jsonResponse({ error: "Invalid folder. Allowed: avatars, posts" }, 400);
      }

      const contentType = request.headers.get("Content-Type") || "image/jpeg";
      if (!contentType.startsWith("image/")) {
        return jsonResponse({ error: "Only image/* content types are allowed" }, 415);
      }

      const body = await request.arrayBuffer();
      if (!body || body.byteLength === 0) {
        return jsonResponse({ error: "Empty request body" }, 400);
      }
      if (body.byteLength > MAX_BYTES) {
        return jsonResponse({ error: "File exceeds 10 MB limit" }, 413);
      }

      const filename = sanitizeSegment(
        url.searchParams.get("filename"),
        `${Date.now()}.jpg`
      );
      const key = `${folder}/${filename}`;

      await env.UTE_BUCKET.put(key, body, {
        httpMetadata: { contentType },
      });

      const base = (env.PUBLIC_BASE_URL || "").trim().replace(/\/+$/, "");
      const publicUrl = base
        ? `${base}/${key}`
        : `${url.origin}/files/${key}`;

      return jsonResponse({ key, url: publicUrl, size: body.byteLength }, 201);
    }

    // 3. Delete image: DELETE /files/<key>
    if (request.method === "DELETE" && url.pathname.startsWith("/files/")) {
      const key = decodeURIComponent(url.pathname.slice("/files/".length));
      if (!key) {
        return jsonResponse({ error: "Missing file key" }, 400);
      }
      await env.UTE_BUCKET.delete(key);
      return jsonResponse({ deleted: key }, 200);
    }

    return jsonResponse({ status: "UTE Connect R2 Worker is running" }, 200);
  },
};
