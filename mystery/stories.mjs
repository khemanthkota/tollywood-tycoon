/* Joins the story files, the same way the Android app and the online server do. */
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';
const root = new URL('../app/src/main/assets/', import.meta.url), json = path => JSON.parse(readFileSync(new URL(path, root), 'utf8'));
export const Game = createRequire(import.meta.url)('../app/src/main/assets/scripts/mystery/engine/game.js');
export const index = json('data/mystery/stories/index.json').stories;
export const stories = Object.fromEntries(index.map(row => { const at = 'data/mystery/stories/' + row.id + '/';
  return [row.id, Game.assemble({ story: json(at + 'story.json'), roles: json(at + 'roles.json'), clues: json(at + 'clues.json'), scenarios: row.scenarios.map(id => json(at + 'scenarios/' + id + '.json')) })]; }));
export function random(seed) { let s = seed >>> 0; return n => { s = (s + 0x6D2B79F5) >>> 0; let t = Math.imul(s ^ s >>> 15, 1 | s); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) % n; }; }
