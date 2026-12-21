const {test} = require('node:test');
const assert = require('node:assert/strict');
const {readFileSync,readdirSync,existsSync} = require('node:fs');
const {join} = require('node:path');
const root = join(__dirname,'../app/src/main/assets');
const server = readFileSync(join(__dirname,'../app/src/main/java/com/cinematycoonbid/game/LocalPartyServer.kt'),'utf8');
const lanPages = ['multiplayer.html','party-modes.html','codewords-lan.html','trivia-lan.html','tv.html'];
test('HTML entry points load organized scripts and styles', () => {
  for (const name of readdirSync(root).filter(s=>s.endsWith('.html'))) {
    const html = readFileSync(join(root,name),'utf8');
    for (const match of html.matchAll(/(?:src|href)="([^"]+\.(?:js|css))"/g)) {
      const path = match[1];
      assert.match(path,/^(scripts|styles)\//,name + ': ' + path);
      assert.ok(existsSync(join(root,path)),name + ': missing ' + path);
      if (lanPages.includes(name)) {
        assert.ok(server.includes('"/'+path+'" -> "'+path+'"'),name + ': LAN route missing '+path);
        assert.ok(server.includes('"/'+path.split('/').pop()+'", "/'+path+'"'),name + ': legacy LAN route missing '+path);
      }
    }
  }
  assert.ok(!readdirSync(root).some(name=>/\.(js|css)$/.test(name)));
});
