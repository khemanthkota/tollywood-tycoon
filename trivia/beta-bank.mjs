import {readFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';

export const BANK_SIZE = 18000;
export const BANK_PATH = 'trivia/archive/bulk-drafts-18000.json'; // archived, never packaged

export function validateBetaBank(questions, size = BANK_SIZE) {
  if (!Array.isArray(questions) || questions.length !== size)
    throw Error('Expected '+size+' beta questions, got '+(Array.isArray(questions)?questions.length:'non-array'));
  const ids = new Set();
  for (const q of questions) {
    if (!q || typeof q.id !== 'string' || !q.id.trim() || ids.has(q.id) ||
        typeof q.prompt !== 'string' || !q.prompt.trim() ||
        !Array.isArray(q.options) || q.options.length !== 4 ||
        q.options.some(o => typeof o !== 'string' || !o.trim()) ||
        !q.options.includes(q.answer) || q.verified !== false) {
      throw Error('Invalid or duplicate unverified beta question: '+q?.id);
    }
    ids.add(q.id);
  }
  return questions.length;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const path = process.argv[2] || BANK_PATH;
  const count = validateBetaBank(JSON.parse(await readFile(path, 'utf8')));
  console.log('Validated '+count+' existing unverified beta questions; no external import required.');
}
