import test from 'node:test';
import assert from 'node:assert/strict';
import {validateBetaBank} from './beta-bank.mjs';

const q = id => ({id,prompt:'Which film?',options:['A','B','C','D'],answer:'A',verified:false});
test('validates complete bank',()=>assert.equal(validateBetaBank([q('a'),q('b')],2),2));
test('rejects short imports, duplicate IDs, malformed options and invalid answers',()=>{
  assert.throws(()=>validateBetaBank([q('a')],2),/Expected/);
  assert.throws(()=>validateBetaBank([q('a'),q('a')],2),/duplicate/);
  assert.throws(()=>validateBetaBank([{...q('a'),options:['A','B']}],1),/Invalid/);
  assert.throws(()=>validateBetaBank([{...q('a'),answer:'Z'}],1),/Invalid/);
});
test('does not falsely label draft content verified',()=>{
  assert.throws(()=>validateBetaBank([{...q('a'),verified:true}],1),/Invalid/);
});
