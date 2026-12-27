/*
 * Estimates one day of use against Cloudflare's free limits: node usage.mjs
 * Message counts per player come from the assumptions below. Change them when real numbers are known.
 */
const FREE = { requests: 100_000, rows: 100_000, gbs: 13_000 };
const PLAY_HOURS = 2, ROOM = 5;              // everyone plays two hours a day, in rooms of five
const ACTIONS = 90;                          // answers, bids, guesses and host taps per player per hour
const SOCKETS = 2.4;                         // party page + game page per player, plus the host desk and a TV per room
const CONNECTS = 12;                         // new connections per player per hour: game switches, returning phones
const PINGS = SOCKETS * 120;                 // one every 30 seconds
const ALARMS = 80 + 90;                      // per room per hour: silent-phone checks + question and bid clocks
export function day(players, { hours = PLAY_HOURS, room = ROOM } = {}) {
  const people = players * hours, rooms = players / room * hours;
  // Incoming WebSocket messages count as 1/20 request. Whether automatic ping answers count is not documented, so they are included.
  const requests = people * (CONNECTS + (ACTIONS + PINGS) / 20) + rooms * ALARMS;
  const rows = people * (ACTIONS + CONNECTS * 2) + rooms * ALARMS + rooms * 200;   // each change saves the room; new alarms are rows too
  // Cloudflare does not bill a room for time while it waits between messages. About 20 ms of work per event.
  const events = people * (ACTIONS + CONNECTS * 2) + rooms * ALARMS;
  return { rooms: Math.ceil(players / room), requests: Math.round(requests), rows: Math.round(rows), gbs: Math.round(events * .02 * .125) };
}
if (process.argv[1]?.endsWith('usage.mjs')) {
  const pct = (n, max) => `${n.toLocaleString('en-US')} (${Math.round(n / max * 100)}%)`;
  console.log(`| Players online together | Rooms of ${ROOM} | Requests per day | Storage writes per day | Working time per day, GB-s |\n|---|---|---|---|---|`);
  for (const n of [20, 100, 500, 1000]) { const d = day(n); console.log(`| ${n} | ${d.rooms} | ${pct(d.requests, FREE.requests)} | ${pct(d.rows, FREE.rows)} | ${pct(d.gbs, FREE.gbs)} |`); }
  let n = 5; while (['requests', 'rows'].every(k => day(n + 5)[k] <= FREE[k])) n += 5; console.log(`\nFree limits are reached at about ${n} players for ${PLAY_HOURS} hours a day.`);
}
