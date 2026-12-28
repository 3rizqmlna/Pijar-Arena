'use strict';
const el=id=>document.getElementById(id);
const chars=new TextEncoder();
const sockets=new Set();
function closeAll(){for(const ws of sockets)ws.close();sockets.clear()}
window.addEventListener('pagehide',closeAll);
el('domain').textContent=location.host;
el('copy').onclick=async()=>{
  try{await navigator.clipboard.writeText(location.host);el('copy').textContent='Tersalin'}
  catch{const r=document.createRange();r.selectNodeContents(el('domain'));const s=getSelection();s.removeAllRanges();s.addRange(r)}
};
const local=['localhost','127.0.0.1'].includes(location.hostname);
async function check(){
  try {
    if(location.protocol!=='https:'&&!local)throw Error();
    const r=await fetch('/api/ws',{cache:'no-store',signal:AbortSignal.timeout(8000)});
    const data=await r.json();
    if(!r.ok||data.protocol!=='PA125')throw Error();
    el('region').textContent=data.region.toUpperCase();
    el('setup').textContent=data.configured?'Konfigurasi terdeteksi. Jalankan tes untuk memeriksa jalur game.':'Lengkapi REDIS_URL dan PIJAR_KEY di Vercel, lalu deploy ulang.';
    el('start').disabled=!data.configured;
  }catch{el('setup').textContent='Status server belum terbaca. Periksa domain produksi, akses publik dan /api/ws.'}
}
function next(ws){
  return new Promise((resolve,reject)=>{
    const done=(fn,value)=>{clearTimeout(timer);ws.onmessage=ws.onclose=ws.onerror=null;fn(value)};
    const timer=setTimeout(()=>done(reject,Error('Balasan terlalu lama. Ulangi tes atau ganti jaringan.')),7000);
    ws.onerror=ws.onclose=()=>done(reject,Error('Koneksi terputus. Periksa WebSocket dan koneksi Redis.'));
    ws.onmessage=event=>done(resolve,new Uint8Array(event.data));
  });
}
async function join(room,role,key){
  const ws=new WebSocket((location.protocol==='https:'?'wss':'ws')+'://'+location.host+'/api/ws');
  sockets.add(ws);ws.binaryType='arraybuffer';
  const pending=next(ws);
  ws.onopen=()=>ws.send(chars.encode('PA125 '+room+' '+role+' '+key));
  const answer=await pending;
  ws.onopen=null;
  if(answer[0]===255 && answer[1]===255)throw Error('Kunci grup ditolak. Cocokkan PIJAR_KEY dengan pengaturan server.');
  if(answer.length!==2||answer[0]||answer[1])throw Error('Redis belum siap. Periksa REDIS_URL dan konfigurasi server.');
  return ws;
}
function show(samples){
  const sorted=samples.slice().sort((a,b)=>a-b),n=samples.length;
  const high=Math.max(120,...sorted)*1.08;
  const mid=n?(sorted[(n-1)>>1]+sorted[n>>1])/2:0;
  el('median').textContent=n?mid.toLocaleString('id-ID',{maximumFractionDigits:1}):'—';
  el('progress').textContent=n+' / 12';
  el('fast').textContent=n?samples.filter(x=>x<60).length+' / '+n:'—';
  el('max').textContent=n?Math.ceil(sorted[n-1])+' ms':'—';
  document.querySelector('.target').style.bottom=(6000/high)+'%';
  for(const b of document.querySelectorAll('.bar'))b.remove();
  for(let i=0;i<12;i++){
    const b=document.createElement('div'),v=samples[i];
    b.className=v>=60?'bar slow':'bar';b.style.height=(v?100*v/high:0)+'%';
    if(v!=null){b.title=(i+1)+' · '+v.toFixed(1)+' ms';const l=document.createElement('span');l.textContent=Math.round(v);b.append(l)}
    el('chart').append(b);
  }
}
function verify(frame,source){
  if(frame.length!==source.length+2 || frame[0]!==0 || frame[1]!==source.length || source.some((x,i)=>x!==frame[i+2]))throw Error('Balasan tidak sesuai. Coba ulangi uji koneksi.');
}
document.querySelector('form').onsubmit=async e=>{
  e.preventDefault();
  if(el('start').disabled)return;
  el('start').disabled=true;el('result').textContent='Menghubungkan dua pemain simulasi…';show([]);
  try{
    const room=Array.from(crypto.getRandomValues(new Uint8Array(16)),x=>x.toString(16).padStart(2,'0')).join('');
    const key=el('key').value;el('key').value='';
    const host=await join(room,0,key),guest=await join(room,1,key);
    const values=[];
    for(let i=0;i<12;i++){
      const data=crypto.getRandomValues(new Uint8Array(80));
      const incoming=next(host),start=performance.now();
      guest.send(data);verify(await incoming,data);
      const reply=next(guest);host.send(data);verify(await reply,data);
      values.push(performance.now()-start);show(values);
      el('result').textContent='Mengukur balasan '+(i+1)+' dari 12…';
      await new Promise(resolve=>setTimeout(resolve,120));
    }
    el('result').textContent=(values.every(v=>v<60)?'Semua sampel di bawah 60 ms. ':'Ada sampel yang mencapai 60 ms atau lebih. ')+'Bandingkan dengan grafik ping di HP tamu saat pertandingan.';
  }catch(error){el('result').textContent=error.message}
  finally{closeAll();el('start').disabled=false}
};
show([]);check();
