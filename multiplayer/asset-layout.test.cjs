const {test} = require('node:test');
const assert = require('node:assert/strict');
const {readFileSync,readdirSync,existsSync} = require('node:fs');
const {join} = require('node:path');
const root = join(__dirname,'../app/src/main/assets');
const server = readFileSync(join(__dirname,'../app/src/main/java/com/cinematycoonbid/game/transport/PartyAssetRoutes.kt'),'utf8');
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
        if (path.split('/').length === 2) assert.ok(server.includes('"/'+path.split('/').pop()+'", "/'+path+'"'),name + ': legacy LAN route missing '+path);
      }
    }
  }
  assert.ok(!readdirSync(root).some(name=>/\.(js|css)$/.test(name)));
});

test('Codewords and Trivia keep page logic and stylesheet files in separate game folders', () => {
  for (const name of ['cinema-codewords.html','codewords-lan.html','trivia.html','trivia-lan.html']) {
    const html = readFileSync(join(root,name),'utf8');
    assert.doesNotMatch(html,/<script>/,name + ': inline script');
    assert.doesNotMatch(html,/<style(?:\s|>)/,name + ': inline stylesheet');
    const game = name.includes('codewords') ? 'codewords' : 'trivia';
    assert.ok(html.includes('scripts/'+game+'/'));
    assert.ok(html.includes('styles/'+game+'/'));
  }
});

test('Auction, party and TV keep page scripts and styles external', () => {
  for (const name of ['index.html','game.html','multiplayer.html','how-to-play.html','party-modes.html','tv.html','privacy.html']) {
    const html = readFileSync(join(root,name),'utf8');
    assert.doesNotMatch(html,/<script(?: id="[^"]+")?>/,name + ': inline script');
    assert.doesNotMatch(html,/<style(?:\s|>)/,name + ': inline stylesheet');
  }
});
test('Former embedded WebP artwork resolves from separate image folders', () => {
  const {dirname,relative,resolve} = require('node:path');
  const files = ['styles/cinema-ui.css','styles/auction/onboarding-art.css','styles/auction/standalone-art.css','styles/auction/lan-art.css'];
  const lanStyles = new Set(['styles/cinema-ui.css','styles/auction/lan-art.css']);
  for (const name of files) {
    const css = readFileSync(join(root,name),'utf8');
    assert.doesNotMatch(css,/data:image\/webp;base64,/);
    const matches = [...css.matchAll(/url\("(\.\.[^"]+\.webp)"\)/g)];
    assert.ok(matches.length > 0, name);
    for (const match of matches) {
      const image = resolve(root,dirname(name),match[1]);
      const path = relative(root,image).replaceAll('\\','/');
      assert.match(path,/^images\//);
      const bytes = readFileSync(image);
      assert.equal(bytes.subarray(0,4).toString(),'RIFF');
      assert.equal(bytes.subarray(8,12).toString(),'WEBP');
      if (lanStyles.has(name)) assert.ok(server.includes('"/'+path+'" -> "'+path+'"'),'LAN route missing '+path);
    }
  }
  assert.ok(server.includes('filename.endsWith(".webp") -> "image/webp"'));
});

test('Turning the host phone or a dark-mode change cannot rebuild the party or Empire screen', () => {
  const manifest = readFileSync(join(__dirname,'..','app','src','main','AndroidManifest.xml'),'utf8');
  for (const name of ['com.cinematycoonbid.game.MainActivity','.empire.CombinedEmpireActivity']) {
    const entry = manifest.split('<activity ').find(part => part.includes('android:name="'+name+'"'));
    for (const change of ['orientation','screenSize','uiMode']) assert.match(entry,new RegExp('configChanges="[^"]*\\b'+change+'\\b'),name);
  }
});
test('How to Play covers every game and connection method', () => {
  const html = readFileSync(join(root,'how-to-play.html'),'utf8');
  for (const guide of ['auction','empire','trivia','codewords','mystery','party','roadtrip','tv','help']) assert.ok(html.includes('data-guide="'+guide+'"'),guide);
});
