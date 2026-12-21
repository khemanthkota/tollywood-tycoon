#!/usr/bin/env node
// Export a complete unverified beta bank. A partial import must not replace it.
import {readFile,writeFile,mkdir} from 'node:fs/promises';
import {dirname} from 'node:path';
import {BANK_SIZE,BANK_PATH,validateBetaBank} from './beta-bank.mjs';
const src=JSON.parse(await readFile('trivia/candidates/bulk-drafts.json','utf8'));
if(!Array.isArray(src)||src.length!==BANK_SIZE)throw Error('Expected '+BANK_SIZE+' drafts, got '+src?.length);
const out=src.map(q=>({id:q.id,industry:q.industry||'Mixed',prompt:q.prompt,options:q.options,answer:q.answer,verified:false}));
validateBetaBank(out);
const destination=process.argv[2]||BANK_PATH;
await mkdir(dirname(destination),{recursive:true});
await writeFile(destination,JSON.stringify(out)+'\n');
console.log('Exported '+out.length+' unverified beta questions to '+destination);
