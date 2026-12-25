const CHAINS = {
  ethereum: "ETHEREUM_RPC",
  bnb: "BNB_RPC",
  polygon: "POLYGON_RPC",
  avalanche: "AVALANCHE_RPC",
  arbitrum: "ARBITRUM_RPC",
  optimism: "OPTIMISM_RPC",
  base: "BASE_RPC",
  solana: "SOLANA_RPC"
};

const EVM_METHODS = new Set([
  "eth_chainId",
  "eth_blockNumber",
  "eth_getBalance",
  "eth_getTransactionCount",
  "eth_getBlockByNumber",
  "eth_getBlockByHash",
  "eth_getTransactionByHash",
  "eth_getTransactionReceipt",
  "eth_call",
  "eth_getLogs"
]);

const SOLANA_METHODS = new Set([
  "getBalance",
  "getAccountInfo",
  "getLatestBlockhash",
  "getSignaturesForAddress",
  "getTransaction",
  "getTokenAccountsByOwner",
  "getTokenSupply"
]);

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff"
    }
  });
}

async function authorized(request, token) {
  const header = request.headers.get("Authorization") || "";
  const supplied = header.startsWith("Bearer ")
    ? header.slice(7)
    : "";

  if (!supplied || supplied.length !== token.length) return false;

  const encoder = new TextEncoder();
  const a = await crypto.subtle.digest("SHA-256", encoder.encode(supplied));
  const b = await crypto.subtle.digest("SHA-256", encoder.encode(token));

  const x = new Uint8Array(a);
  const y = new Uint8Array(b);

  let mismatch = 0;
  for (let i = 0; i < x.length; i++) mismatch |= x[i] ^ y[i];

  return mismatch === 0;
}

function validRpcBody(body, chain) {
  if (!body || Array.isArray(body) || typeof body !== "object") return false;
  if (body.jsonrpc !== "2.0") return false;
  if (!Object.hasOwn(body, "id")) return false;
  if (typeof body.method !== "string") return false;
  if (!Array.isArray(body.params)) return false;

  const allowed = chain === "solana" ? SOLANA_METHODS : EVM_METHODS;
  if (!allowed.has(body.method)) return false;

  if (chain !== "solana" && body.method === "eth_getLogs") {
    const filter = body.params[0];

    if (!filter || typeof filter !== "object" || Array.isArray(filter)) {
      return false;
    }

    if (filter.fromBlock && filter.toBlock &&
        /^0x[0-9a-f]+$/i.test(filter.fromBlock) &&
        /^0x[0-9a-f]+$/i.test(filter.toBlock)) {
      const from = Number.parseInt(filter.fromBlock, 16);
      const to = Number.parseInt(filter.toBlock, 16);

      if (to < from || to - from > 5000) return false;
    }
  }

  return true;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "GET" && url.pathname === "/health") {
      return json({
        app: "WalletFinderPro",
        status: "online",
        version: "1.1"
      });
    }

    if (request.method !== "POST") {
      return json({ error: "Method not allowed" }, 405);
    }

    const match = url.pathname.match(/^\/api\/rpc\/([a-z]+)$/);

    if (!match) {
      return json({ error: "Not found" }, 404);
    }

    if (!env.API_ACCESS_TOKEN) {
      return json({ error: "Backend authentication not configured" }, 503);
    }

    if (!await authorized(request, env.API_ACCESS_TOKEN)) {
      return json({ error: "Unauthorized" }, 401);
    }

    const chain = match[1];
    const binding = CHAINS[chain];

    if (!binding) {
      return json({ error: "Unsupported chain" }, 400);
    }

    const upstream = env[binding];

    if (!upstream) {
      return json({ error: "RPC provider not configured" }, 503);
    }

    let upstreamUrl;

    try {
      upstreamUrl = new URL(upstream);
      if (upstreamUrl.protocol !== "https:") {
        return json({ error: "Invalid RPC configuration" }, 500);
      }
    } catch {
      return json({ error: "Invalid RPC configuration" }, 500);
    }

    let raw;
    try {
      raw = await request.text();
    } catch {
      return json({ error: "Invalid request" }, 400);
    }

    if (new TextEncoder().encode(raw).length > 16384) {
      return json({ error: "Request too large" }, 413);
    }

    let body;
    try {
      body = JSON.parse(raw);
    } catch {
      return json({ error: "Invalid JSON" }, 400);
    }

    if (!validRpcBody(body, chain)) {
      return json({ error: "RPC method or parameters not allowed" }, 403);
    }

    try {
      const response = await fetch(upstreamUrl.toString(), {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Accept": "application/json"
        },
        body: JSON.stringify(body),
        signal: AbortSignal.timeout(15000)
      });

      if (!response.ok) {
        return json({ error: "RPC provider unavailable" }, 502);
      }

      const result = await response.json();
      return json(result);
    } catch {
      return json({ error: "RPC request failed" }, 502);
    }
  }
};
