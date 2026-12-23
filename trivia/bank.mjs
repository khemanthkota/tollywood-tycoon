import {readFileSync} from 'node:fs';
import {createRequire} from 'node:module';
export const selector = createRequire(import.meta.url)('../app/src/main/assets/scripts/trivia/selector.js');
const root = new URL('../app/src/main/assets/trivia/', import.meta.url);
export const readBundle = () => {
  const manifest = JSON.parse(readFileSync(new URL('manifest.json', root), 'utf8'));
  return {manifest, categories: Object.fromEntries(manifest.categories.map(c => [c.id, JSON.parse(readFileSync(new URL(c.file, root), 'utf8'))]))};
};
export const loadBank = () => selector.createBank(readBundle());
