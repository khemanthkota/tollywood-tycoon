import { cp, mkdir, readFile, writeFile } from 'node:fs/promises';

const here = new URL('.', import.meta.url);
const assets = new URL('../app/src/main/assets/', here);
const output = new URL('.generated/', here);
const read = async name => JSON.parse(await readFile(new URL(name, assets), 'utf8'));

await mkdir(new URL('public/styles/', output), { recursive: true });
const manifest = await read('trivia/manifest.json');
const categories = Object.fromEntries(await Promise.all(manifest.categories.map(async row =>
  [row.id, await read('trivia/' + row.file)])));
await writeFile(new URL('bank.json', output), JSON.stringify({ manifest, categories }));
for (const name of ['worker.mjs', 'room.mjs']) await cp(new URL(name, here), new URL(name, output));
// Keep the existing CommonJS/browser sources byte-for-byte in their original layout.
for (const name of ['scripts/cinema-rules.js', 'scripts/trivia/selector.js']) {
  await cp(new URL(name, assets), new URL(name, output));
}
for (const name of ['online-trivia.html', 'scripts/trivia/online.js', 'styles/trivia/online.css']) {
  await cp(new URL(name, assets), new URL('public/' + (name === 'online-trivia.html' ? 'index.html' : name), output));
}
