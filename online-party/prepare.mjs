/* Collects what the online server needs: the same pages the phone serves to guests, and the question bank, which stays on the server. */
import { cp, mkdir, readFile, rm, writeFile } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url)), app = join(here, '../app/src/main'), assets = join(app, 'assets'), out = join(here, '.generated');
const json = async path => JSON.parse(await readFile(join(assets, path), 'utf8'));
const copy = async (from, to) => { await mkdir(dirname(to), { recursive: true }); await cp(from, to); };

await rm(out, { recursive: true, force: true });
const routes = await readFile(join(app, 'java/com/cinematycoonbid/game/transport/PartyAssetRoutes.kt'), 'utf8');
const files = new Set([...routes.matchAll(/-> "([\w./-]+\.(?:html|js|css|webp))"/g)].map(m => m[1]));
if (files.size < 40) throw Error('The list of party pages could not be read from PartyAssetRoutes.kt');
for (const file of files) await copy(join(assets, file), join(out, 'public', file));
await writeFile(join(out, 'public/_headers'), `/*
  X-Content-Type-Options: nosniff
  Referrer-Policy: no-referrer
  Content-Security-Policy: default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data: https://upload.wikimedia.org; connect-src 'self' wss: https://en.wikipedia.org; object-src 'none'; base-uri 'none'; form-action 'none'; frame-ancestors 'self'
`);
const manifest = await json('trivia/manifest.json');
// Only what a round needs. Sources and explanations stay out of the server's memory.
const slim = ({ id, category, industry, difficulty, language, question, options, answer, topics }) => ({ id, category, industry, difficulty, language, question, options, answer, topics });
const categories = Object.fromEntries(await Promise.all(manifest.categories.map(async row => [row.id, (await json('trivia/' + row.file)).map(slim)])));
await writeFile(join(out, 'bank.json'), JSON.stringify({ manifest, categories }));
// Every playable mystery. Like the questions, the stories stay on the server.
const at = 'data/mystery/stories/', index = await json(at + 'index.json');
await writeFile(join(out, 'stories.json'), JSON.stringify({ stories: await Promise.all(index.stories.map(async ({ id, scenarios }) => ({
  story: await json(`${at}${id}/story.json`), roles: await json(`${at}${id}/roles.json`), clues: await json(`${at}${id}/clues.json`), scenarios: await Promise.all(scenarios.map(x => json(`${at}${id}/scenarios/${x}.json`))) }))) }));
for (const file of ['scripts/mystery/engine/clues.js', 'scripts/mystery/engine/cases.js', 'scripts/mystery/engine/game.js', 'scripts/cinema-rules.js', 'scripts/trivia/selector.js']) await copy(join(assets, file), join(out, 'assets', file));
for (const file of ['worker.mjs', 'party.mjs', 'rules.mjs', 'tv-remote.mjs']) await copy(join(here, file), join(out, file));
console.log(`Prepared ${files.size} pages and pictures, and ${Object.values(categories).flat().length} questions.`);
