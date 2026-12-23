// Node 22+ built-in WebSocket. Run: node scripts/ws-load-test.mjs https://your-backend-host 50
const base = process.argv[2] || "http://localhost:8080";
const count = Number(process.argv[3] || 50);
const httpBase = base.replace(/\/$/, "");
const wsBase = httpBase.replace(/^http/, "ws");
const response = await fetch(`${httpBase}/api/matches/demo/balls?since=0`);
if (!response.ok) throw new Error(`Cannot read balls: HTTP ${response.status}`);
const { balls } = await response.json();
const since = balls.reduce((max, ball) => Math.max(max, ball.seq), 0);
const clients = [];
const received = new Map();
let ready = 0;
let targetSeq = null;
let finished = false;
const start = Date.now();
const timeout = setTimeout(() => finish(new Error("Timed out waiting for the same live ball on every client")), 15000);
function finish(error) {
  if (finished) return; finished = true; clearTimeout(timeout);
  for (const ws of clients) try { ws.close(); } catch {}
  if (error) { console.error(error.message); process.exitCode = 1; return; }
  const values = [...received.values()];
  const maxLatency = Math.max(...values); const minLatency = Math.min(...values);
  console.log(`Clients: ${count}; same ball seq: ${targetSeq}; min latency: ${minLatency}ms; max latency: ${maxLatency}ms; elapsed: ${Date.now()-start}ms`);
  if (values.length !== count || maxLatency > 1000) { console.error("FAIL: not every client received the same ball within 1 second"); process.exitCode = 1; }
  else console.log("PASS: all connected clients received the same live ball within 1 second");
}
for (let i=0;i<count;i++) {
  const ws = new WebSocket(`${wsBase}/ws?matchId=demo&since=${since}`); clients.push(ws);
  ws.addEventListener("open", () => { ready++; });
  ws.addEventListener("message", event => {
    let msg; try { msg = JSON.parse(event.data); } catch { return; }
    if (msg.type !== "ball" || msg.seq <= since || finished) return;
    if (targetSeq === null) targetSeq = msg.seq;
    if (msg.seq !== targetSeq || received.has(i)) return;
    received.set(i, Date.now() - Number(msg.sentAt || Date.now()));
    if (received.size === count) finish();
  });
  ws.addEventListener("error", () => {});
}
console.log(`Connecting ${count} clients; waiting for all sockets to receive the next ball...`);
