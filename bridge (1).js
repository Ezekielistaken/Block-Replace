// Usage:  node bridge.js YOUR_TIKTOK_USERNAME     (you must be LIVE)
const { TikTokLiveConnection, WebcastEvent } = require('tiktok-live-connector');

const username = (process.argv[2] || '').replace('@', '');
if (!username) { console.error('Usage: node bridge.js <tiktok username>'); process.exit(1); }

const MOD = 'http://127.0.0.1:8765/event';
const send = (o) => fetch(MOD, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(o) })
  .catch(() => console.log('(Minecraft not listening - is the world loaded?)'));

function connect() {
  const conn = new TikTokLiveConnection(username);

  conn.on(WebcastEvent.CHAT, (d) => {
    const user = d.user?.uniqueId ?? d.uniqueId ?? 'unknown';
    console.log(`[chat] ${user}: ${d.comment}`);
    send({ type: 'chat', user, text: d.comment });
  });

  conn.on(WebcastEvent.GIFT, (d) => {
    const user = d.user?.uniqueId ?? d.uniqueId ?? 'unknown';
    const name = d.giftDetails?.giftName ?? d.giftName ?? '';
    const type = d.giftDetails?.giftType ?? d.giftType;
    if (type === 1 && !d.repeatEnd) return;           // streak still going: wait for the end
    console.log(`[gift] ${user}: ${name} x${d.repeatCount || 1}`);
    send({ type: 'gift', user, text: name, count: d.repeatCount || 1 });
  });

  conn.on(WebcastEvent.DISCONNECTED, () => { console.log('Disconnected, retrying in 10s...'); setTimeout(connect, 10000); });
  conn.connect()
    .then((s) => console.log(`Connected to @${username} (room ${s.roomId})`))
    .catch((e) => { console.error('Connect failed:', e.message || e, '- retrying in 10s'); setTimeout(connect, 10000); });
}
connect();
