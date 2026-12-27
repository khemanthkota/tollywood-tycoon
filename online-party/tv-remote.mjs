/*
 * Host controls on a TV. The TV shows a number, the host phone allows that number, and from then on the server passes the
 * TV's button presses to the host phone, which stays the only page that runs the game. PartyTvRemote.kt does the same on Wi-Fi.
 * state: {keys: {conn: key}, approved: [key], asks: {conn: number}, panel}
 */
import { fail, text } from './rules.mjs';

const MAX_APPROVED = 5, MAX_PANEL = 7000, MAX_ACTION = 400;
export const newRemote = () => ({ keys: {}, approved: [], asks: {}, panel: null });
export const allowed = (r, conn) => !!r.keys[conn] && r.approved.includes(r.keys[conn]);
const plain = (value, limit) => value && typeof value === 'object' && !Array.isArray(value) && JSON.stringify(value).length <= limit ? value : fail('Invalid TV message');

/** Called for every TV that starts watching. A TV that was allowed before keeps its controls after a reload. */
export function watch(r, conn, key, send) {
  if (/^[A-Za-z0-9-]{16,64}$/.test(text(key))) r.keys[conn] = text(key);
  if (allowed(r, conn)) send(conn, { type: 'party_tv_control', on: true, panel: r.panel });
}
export function drop(r, conn) { delete r.keys[conn]; delete r.asks[conn]; }
export function ask(r, conn, hosts, random, send) {
  if (!r.keys[conn]) fail('Open the TV page again');
  if (allowed(r, conn)) { send(conn, { type: 'party_tv_control', on: true, panel: r.panel }); return; }
  if (!hosts.length) fail('The host phone is not connected right now');
  let number = r.asks[conn] ?? 10 + random(90);
  while (Object.entries(r.asks).some(([c, n]) => c !== conn && n === number)) number = 10 + (number - 9) % 90;
  r.asks[conn] = number;
  send(conn, { type: 'party_tv_number', number });
  for (const host of hosts) send(host, { type: 'party_tv_request', number });
}
/** Without a number, the host takes the controls away from every TV. */
export function answer(r, m, tvs, send) {
  if (m.number === undefined) { r.approved = []; for (const c of tvs) send(c, { type: 'party_tv_control', on: false }); return; }
  const conn = Object.keys(r.asks).find(c => r.asks[c] === Number(m.number)) ?? fail('That TV stopped asking');
  delete r.asks[conn];
  if (m.allow === true) r.approved = [...r.approved.filter(k => k !== r.keys[conn]), r.keys[conn]].slice(-MAX_APPROVED);
  send(conn, { type: 'party_tv_control', on: m.allow === true, denied: m.allow !== true, panel: m.allow === true ? r.panel : null });
}
export function show(r, panel, tvs, send) {
  r.panel = plain(panel, MAX_PANEL);
  for (const c of tvs) if (allowed(r, c)) send(c, { type: 'party_panel', panel: r.panel });
}
export function press(r, conn, action, hosts, send) {
  if (!allowed(r, conn)) fail('Ask the host phone to allow this TV first');
  const checked = plain(action, MAX_ACTION);
  if (!hosts.length) fail('The host phone is not connected right now');
  send(hosts[hosts.length - 1], { type: 'party_remote', action: checked });
}
