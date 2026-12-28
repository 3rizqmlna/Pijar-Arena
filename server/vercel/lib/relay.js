import http from 'node:http';
import {randomBytes, timingSafeEqual} from 'node:crypto';
import Redis from 'ioredis';
import {WebSocketServer, WebSocket} from 'ws';

const INVALID = Buffer.from([255,255]), DOWN = Buffer.from([255,254]), READY = Buffer.from([0,0]);
const validKey = s => typeof s === 'string' && /^[a-zA-Z0-9_-]{12,64}$/.test(s);
const MAX_BYTES = 7000;
function matchKey(given, saved) {
  const a=Buffer.from(given), b=Buffer.from(saved);
  return a.length===b.length && timingSafeEqual(a,b);
}
function redisAddress(env) {
  const url=env.REDIS_URL || env.KV_URL || '';
  try {
    const u = new URL(url);
    if (u.protocol==='rediss:' && u.hostname && !u.search && !u.hash) return url;
    if (!env.VERCEL && u.protocol==='redis:' && ['127.0.0.1','localhost'].includes(u.hostname) && !u.search && !u.hash) return url;
  } catch {}
  return '';
}

export function createRelay(env) {
  const key=env.PIJAR_KEY, address=redisAddress(env);
  const server=http.createServer((req,res)=>{
    res.writeHead(req.method==='GET' ? 200:405, {'Cache-Control':'no-store','Content-Type':'application/json; charset=utf-8'});
    res.end(JSON.stringify({protocol:'PA125',region:env.VERCEL_REGION||'local',configured:!!address && validKey(key)}));
  });
  const wss = new WebSocketServer({noServer:true,perMessageDeflate:false,maxPayload:MAX_BYTES});
  const owner=randomBytes(12);
  const rooms=new Map();
  const namespace='pijar125:'+(env.VERCEL_ENV || 'local')+':';
  let active=null;
  function stop(bus) {
    if(!bus || bus.closed)return;
    bus.closed=true;
    if(active===bus)active=null;
    for(const [channel,room] of rooms)if(room.bus===bus){
      rooms.delete(channel);
      for (const ws of room.members) ws.close(1011,'relay');
    }
    bus.sub.disconnect();bus.pub.disconnect();
  }
  function openBus(){
    if(active)return active;
    const client=()=>new Redis(address,{lazyConnect:true,enableReadyCheck:false,
      connectTimeout:3700,enableOfflineQueue:false,autoResendUnfulfilledCommands:false,
      maxRetriesPerRequest:0,autoResubscribe:false,retryStrategy:()=>null});
    const b={sub:client(),pub:client(),closed:false};
    active=b;
    for(const c of [b.sub,b.pub]){
      c.on('error',()=>stop(b));
      c.once('end',()=>stop(b));
    }
    b.sub.on('messageBuffer',(label,buf)=>{
      const room=rooms.get(label.toString());
      if(!room || room.bus!==b || buf.length<42 || buf.length>MAX_BYTES+13 ||
         buf[12]>1 || buf.subarray(0,12).equals(owner))return;
      deliver(room,buf[12],buf.subarray(13));
    });
    b.ready=Promise.all([b.pub.connect(),b.sub.connect()]);
    return b;
  }
  function deliver(room,side,payload){
    const frame=Buffer.allocUnsafe(2+payload.length);
    frame.writeUInt16BE(payload.length);payload.copy(frame,2);
    for(const dst of room.members){
      if(dst.side===side || dst.readyState!==WebSocket.OPEN)continue;
      if(dst.bufferedAmount>160000){dst.close(1013,'slow');continue;}
      dst.send(frame,{binary:true});
    }
  }
  async function attach(ws,channel){
    const b=openBus();
    try{
      await b.ready;
      if(ws.readyState!==WebSocket.OPEN || b.closed)throw Error();
      let room=rooms.get(channel);
      if(!room){
        room={bus:b,members:new Set(),pending:0};
        rooms.set(channel,room);
        room.ready=b.sub.subscribe(channel);
      }
      room.pending++;
      try{
        await room.ready;
        if(b.closed || ws.readyState!==WebSocket.OPEN)throw Error();
        if(room.members.size>=12){ws.close(1013,'full');return;}
        room.members.add(ws);
        ws.room=room;ws.channel=channel;
        ws.send(READY);
      }finally{
        room.pending--;
        release(channel,room);
      }
    }catch(e){
      if(ws.readyState===WebSocket.OPEN)stop(b);
      throw e;
    }finally{idle(b);}
  }
  function idle(b){
    if(rooms.size || b.closed || b.idle)return;
    b.idle=setTimeout(()=>{b.idle=null;if(!rooms.size)stop(b)},9000);
    b.idle.unref();
  }
  function release(channel,room){
    if(room.pending || room.members.size || rooms.get(channel)!==room)return;
    rooms.delete(channel);
    room.bus.sub.unsubscribe(channel).catch(()=>stop(room.bus));
    idle(room.bus);
  }
  function fail(ws,packet){
    if(ws.readyState!==WebSocket.OPEN)return;
    ws.send(packet);ws.close(1008);
  }
  server.on('upgrade',(req,sock,head)=>{
    const origin=req.headers.origin;
    if(req.url!=='/api/ws'||wss.clients.size>=128||
       (origin && origin!=='https://'+req.headers.host && !(env.VERCEL==null&&origin==='http://'+req.headers.host))){
       sock.end('HTTP/1.1 403 Forbidden\r\nConnection: close\r\n\r\n');return;
    }
    wss.handleUpgrade(req,sock,head,ws=>wss.emit('connection',ws,req));
  });
  wss.on('connection',ws=>{
    let starting=false,window=Date.now(),count=0,bytes=0,seen=window;
    const timer=setInterval(()=>{
      if(Date.now()-seen>(ws.room?25000:8000))ws.terminate();
    },4000);
    timer.unref();
    ws.on('error',()=>ws.terminate());
    ws.once('close',()=>{
      clearInterval(timer);
      if(ws.room){ws.room.members.delete(ws);release(ws.channel,ws.room);}
    });
    ws.on('message',(data,binary)=>{
      const now=Date.now();
      if(now-window>=1000){count=0;bytes=0;window=now;}
      seen=now;
      if(!binary || ++count>135 || (bytes+=data.length)>215000){ws.close(1008);return;}
      if(!ws.room){
        if(starting || data.length>112){ws.close(1008);return;}
        starting=true;
        const hello=/^PA125 ([0-9a-f]{32}) ([01]) ([a-zA-Z0-9_-]{12,64})$/.exec(data.toString('latin1'));
        if(!validKey(key)||!address){fail(ws,DOWN);return;}
        if(!hello || !matchKey(hello[3],key)){fail(ws,INVALID);return;}
        ws.side=Number(hello[2]);
        attach(ws,namespace+hello[1]).catch(()=>fail(ws,DOWN));
        return;
      }
      const room=ws.room,b=room.bus;
      if(data.length<29 || data.length>MAX_BYTES || b.closed){ws.close(1008);return;}
      // Clients on the same instance get the event without waiting for Redis.
      // Every other instance receives it from Pub/Sub. No replay of missed shots.
      deliver(room,ws.side,data);
      if((b.outstanding||0)>300){stop(b);return;}
      b.outstanding=(b.outstanding||0)+1;
      b.pub.publish(ws.channel,Buffer.concat([owner,Buffer.from([ws.side]),data]))
        .catch(()=>stop(b)).finally(()=>b.outstanding--);
    });
  });
  server.once('close',()=>{for(const client of wss.clients)client.terminate();stop(active);wss.close()});
  return server;
}
