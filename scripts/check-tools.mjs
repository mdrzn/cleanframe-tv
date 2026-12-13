import {openPreview} from './browser.mjs';
import assert from 'node:assert/strict';
const preview = await openPreview({publicFonts:true});
try {
  const page = await preview.browser.newPage({viewport:{width:1280,height:720}});
  const failures = [];
  page.on('pageerror', e => failures.push(e.message));
  await page.addInitScript(() => {
    window.calls = [];
    window.CleanFrameAndroid = {
      appsJson() {
        calls.push('apps');
        return JSON.stringify([
          {appId:'org.smarttube.stable',name:'Custom Tube',custom:true,kind:'app'},
          {appId:'tv.twitch.android.app',name:'Twitch',kind:'app'},
          {appId:'com.s0und.s0undtv',name:'s0undTV',kind:'app'},
          {appId:'example.extra',name:'Extra',kind:'app'}
        ]);
      },
      is24Hour(){return true}, takeConfig(){return ''}, photosJson(){return '[]'}, setPhotoSource(){},
      buttonsJson(){return JSON.stringify({enabled:true,buttons:[{code:193,name:'Netflix',target:'org.smarttube.stable'}]})},
      learnButton(){calls.push('learn');return ''}, cancelLearnButton(){calls.push('cancel')},
      setGesture(...args){calls.push(args)}, online(){return false},
      backup(web){localStorage.snapshot=JSON.stringify({web});return true},
      snapshot(){return localStorage.snapshot}, restore(){return true}
    };
  });
  const ready = () => page.waitForFunction(()=>window.ShoreQA?.ready(),null,{timeout:6000});
  await page.goto(preview.baseURL+'/home/');
  await ready();
  assert.deepEqual(await page.evaluate(()=>calls),['apps']);
  assert.equal(await page.evaluate(()=>ShoreQA.where().focus),'Custom Tube');
  const group = name=>page.evaluate(name=>{
    ShoreQA.scene('settings'); ShoreQA.activate('settings.group.android'); ShoreQA.activate('android.'+name);
  },name);
  const nav = (...keys)=>page.evaluate(keys=>ShoreQA.nav(keys),keys);
  const home = ()=>page.evaluate(()=>CleanFrameHome());
  const selected = ()=>page.locator('#tools .selected span').textContent({timeout:1500});
  const options = ()=>page.evaluate(()=>JSON.parse(localStorage['cleanframe.options.v1']));
  await group('buttons');
  await page.evaluate(()=>ShoreQA.activate('buttons.add'));
  await home();
  assert.deepEqual(await page.evaluate(()=>calls.slice(-2)),['learn','cancel']);
  await group('tools');
  assert.equal(await selected(),'Quick settings');
  await nav('down','ok');
  assert.equal((await options()).menu,true);
  await home();
  await page.keyboard.down('Enter'); await page.waitForTimeout(740); await page.keyboard.up('Enter');
  assert.equal(await selected(),'Close app');
  await nav('down','ok');
  assert.ok(await page.evaluate(()=>ShoreQA.state().draft));
  await home();
  await group('tools');
  await nav('down','down','ok');
  await page.getByText('Extra',{exact:true}).last().click({timeout:2000});
  await page.getByText('Hide app',{exact:true}).click({timeout:2000});
  assert.deepEqual((await options()).hidden,['example.extra']);
  await group('tools');
  await nav('down','down','down','down','ok','ok','down','ok','down','ok');
  assert.deepEqual(await page.evaluate(()=>calls.at(-1)),[193,'twice','@last']);
  await home();
  await page.evaluate(()=>CleanFrameShortcut('@quick'));
  assert.equal(await selected(),'Last app');
  await nav('down','down','ok','down','ok');
  assert.equal((await options()).favourites.length,1);
  await nav('down','ok');
  assert.equal((await options()).lock,true);
  await home();
  await group('tools');
  await nav(...Array(7).fill('down'),'ok');
  assert.ok(await page.locator('#offline').isVisible());
  await nav('down','down','ok','ok','down','ok');
  assert.ok(await page.evaluate(()=>localStorage.snapshot));
  await home();
  await group('tools');
  await nav(...Array(8).fill('down'));
  await Promise.all([page.waitForEvent('load'),nav('ok')]);
  await ready();
  await group('tools');
  assert.equal(await selected(),'Impostazioni rapide');
  await nav(...Array(9).fill('down'),'ok','down','ok','down');
  await Promise.all([page.waitForEvent('load'),nav('ok')]);
  await ready();
  assert.ok(!(await options()).it);
  assert.deepEqual(failures,[]);
  console.log('Personalisation, holds, gestures, app hiding, photos, offline, Italian and backup passed.');
} finally { await preview.close(); }
