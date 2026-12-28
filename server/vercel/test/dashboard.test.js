import test from 'node:test';
import assert from 'node:assert/strict';
import {randomBytes} from 'node:crypto';
import {once} from 'node:events';
import {readFileSync} from 'node:fs';
import vm from 'node:vm';
import {WebSocket} from 'ws';
import {createRelay} from '../lib/relay.js';

test('Run the dashboard over 2 loopback WebSockets and 12 verified roundtrips', {
  skip: !process.env.REDIS_URL?.startsWith('redis://127.0.0.1:'), timeout:13000
},async t=>{
  const key=randomBytes(16).toString('hex');
  const server=createRelay({REDIS_URL:process.env.REDIS_URL,PIJAR_KEY:key});
  server.listen(0,'127.0.0.1');await once(server,'listening');
  t.after(()=>server.close());
  const host='127.0.0.1:'+server.address().port;
  const elt=()=>({style:{},disabled:true,append(){},remove(){}});
  const tags={};
  for(const m of readFileSync('public/index.html','utf8').matchAll(/ id="([^"]+)"/g))tags[m[1]]=elt();
  const form=elt();
  const doc={getElementById:id=>tags[id],querySelector:name=>name==='form'?form:elt(),querySelectorAll:()=>[],createElement:elt};
  const ctx={window:{addEventListener(){}},document:doc,crypto,location:new URL('http://'+host),
    TextEncoder,Uint8Array,AbortSignal,setTimeout,clearTimeout,WebSocket,performance,fetch:(path,opts)=>fetch('http://'+host+path,opts)};
  vm.runInNewContext(readFileSync('public/ping.js','utf8'),ctx);
  for(let i=0;i<60&&tags.start.disabled;i++)await new Promise(r=>setTimeout(r,25));
  assert(!tags.start.disabled);
  tags.key.value=key;await form.onsubmit({preventDefault(){}});
  assert.equal(tags.progress.textContent,'12 / 12',tags.result.textContent);
  assert.equal(tags.key.value,'');
  assert.match(tags.max.textContent,/ms/);
  assert(!tags.start.disabled);
});
