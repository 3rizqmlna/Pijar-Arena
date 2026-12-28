import {test} from 'node:test';
import assert from 'node:assert/strict';
import {once} from 'node:events';
import {randomBytes} from 'node:crypto';
import {WebSocket} from 'ws';
import {createRelay} from '../lib/relay.js';

const token=randomBytes(18).toString('hex');
const channel=randomBytes(16).toString('hex');
const text=(k,role,id=channel)=>Buffer.from('PA125 '+id+' '+role+' '+k);
const local=process.env.REDIS_URL?.startsWith('redis://127.0.0.1:');
const wait=ms=>new Promise(r=>setTimeout(r,ms));
async function server(t,options){
 const s=createRelay(options);
 s.listen(0,'127.0.0.1');await once(s,'listening');
 const base='127.0.0.1:'+s.address().port;
 const clients=[];
 t.after(async()=>{for(const c of clients)c.terminate();await new Promise(r=>s.close(r))});
 return {base,join:async (hello,result=0)=>{
  const ws=new WebSocket('ws://'+base+'/api/ws');clients.push(ws);await once(ws,'open');
  const answer=once(ws,'message');ws.send(hello);
  const [data,binary]=await answer;
  assert(binary);assert.equal(data.readUInt16BE(),result);
  return ws;
 }};
}
test('Status omits secrets. Production requires TLS. Missing configuration stays closed.',{timeout:5000},async t=>{
 const svc=await server(t,{PIJAR_KEY:token,REDIS_URL:'redis://127.0.0.1:8811',VERCEL:'1',VERCEL_REGION:'sin1'});
 const r=await fetch('http://'+svc.base+'/api/ws');
 assert.deepEqual(await r.json(),{protocol:'PA125',region:'sin1',configured:false});
 await svc.join(text(token,1),65534);
});
test('Refuse incorrect key without calling Redis',{timeout:5000},async t=>{
 const svc=await server(t,{PIJAR_KEY:token,REDIS_URL:'rediss://unused.invalid:6379'});
 await svc.join(text(token+'x',1),65535);
 await svc.join(Buffer.from('bad request'),65535);
});
test('Cross-instance pubsub, isolated room, both directions, no duplicate or replay',{skip:!local,timeout:10000},async t=>{
 const conf={PIJAR_KEY:token,REDIS_URL:process.env.REDIS_URL};
 const a=await server(t,conf),b=await server(t,conf);
 const host=await a.join(text(token,0)),other=await b.join(text(token,1,randomBytes(16).toString('hex')));
 const onA=await a.join(text(token,1)),onB=await b.join(text(token,1));
 let logs=[[],[],[],[]];
 for(const [i,ws] of [host,onA,onB,other].entries())ws.on('message',b=>{assert.equal(b.readUInt16BE(),b.length-2);logs[i].push(b[2])});
 const pkt=(x,n=29)=>Buffer.alloc(n,x);
 host.send(pkt(1));host.send(pkt(2,7000));onB.send(pkt(3));
 for(let i=0;i<100&&logs.flat().length<5;i++)await wait(10);
 await wait(60);
 assert.deepEqual(logs,[[3],[1,2],[1,2],[]]);
 const gone=once(onB,'close');onB.close();await gone;
 host.send(pkt(5));await wait(100);
 const late=await b.join(text(token,1));
 let seen=[];late.on('message',b=>seen.push(b[2]));
 host.send(pkt(6));await wait(140);assert.deepEqual(seen,[6]);
 const dropped=once(late,'close');late.send(pkt(1,28));assert.equal((await dropped)[0],1008);
});
