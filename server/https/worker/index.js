const headers={"cache-control":"no-store","x-content-type-options":"nosniff","referrer-policy":"no-referrer","X-Robots-Tag":"noindex, nofollow"};
function reply(body,status=200,type="text/plain"){return new Response(body,{status,headers:{...headers,"content-type":type+"; charset=utf-8"}})}
const page=`<!DOCTYPE html><html lang="id"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Jalur pertandingan · Pijar Arena</title>
<style>*{box-sizing:border-box}body{margin:0;background:#081421;color:#f4f9ff;font:16px/1.52 system-ui,sans-serif}main{max-width:670px;margin:7vh auto;padding:28px}header{display:flex;align-items:center;gap:14px;font-size:13px;letter-spacing:2px;font-weight:800}svg{width:45px;height:45px}h1{font:600 clamp(38px,6vw,54px)/1.05 Georgia,serif;letter-spacing:-1px;margin:54px 0 18px}p,li{color:#bfd2e6}button{background:#94cdff;color:#071b30;font:750 16px system-ui;border:0;padding:15px 25px;border-radius:9px;cursor:pointer}button:disabled{opacity:.6}output{display:block;padding:18px 0 24px;color:#a7dbff;font-weight:600;min-height:72px}section,footer{border-top:1px solid #324660;padding:16px 0}h2{font-size:19px}ol{padding-left:22px}li{margin:10px 0}b{color:white}footer{font-size:13px;color:#a0bada}</style>
<main><header><svg viewBox="0 0 64 64"><path fill="#69adff" d="M1 55L23 9H30L8 55Z"/><path fill="#c2e6ff" d="M13 55L35 9H56L62 17L52 38H34L39 28H46L50 20H41L24 55Z"/><path fill="#fff" d="M33 44H55L50 55H28Z"/></svg>PIJAR ARENA</header>
<h1>Jalur pertandingan</h1><p>Tes apakah dua pemain simulasi bisa saling mengirim pesan melalui jalur Pijar. Tes ini tidak memakai kode ruang, kamera atau lokasi.</p>
<button id="test">Uji dua arah</button><output id="result" aria-live="polite">Belum diuji</output>
<section><h2>Main bersama teman</h2><ol><li>Di Pijar Arena 12.4, pilih <b>Online → Server → Pijar HTTPS</b> di HP admin. Jalankan <b>Uji online</b>.</li><li>Buat ruang, lalu bagikan QR kepada pemain. Teman memilih <b>Online → Gabung dengan QR</b>.</li><li>Buka <b>Kalibrasi → Uji bidik</b> bergantian sebelum masuk ronde.</li></ol></section>
<footer>SANSGAME STATION · Perantara ini meneruskan paket terenkripsi. Pesan hanya bisa diambil selama 8 detik. Entri kedaluwarsa dibersihkan saat ada lalu lintas baru. Keberhasilan tes web hanya berlaku untuk jaringan yang sedang kamu gunakan.</footer></main>
<script>
const btn=document.querySelector("button"),out=document.querySelector("output");
function random(){return Array.from(crypto.getRandomValues(new Uint8Array(16)),v=>v.toString(16).padStart(2,"0")).join("")}
btn.onclick=async()=>{
 btn.disabled=true;out.textContent="Mengirim pesan uji…";
 try{
 let room=random(),a=btoa(random()+random()),b=btoa(random()+random());
 async function ping(lane,body){
 const r=await fetch("/v1",{method:"POST",body:room+" "+lane+" 0 "+body,headers:{"Content-Type":"text/plain"},signal:AbortSignal.timeout(8000)});
 if(!r.ok)throw Error("HTTP "+r.status);
 const s=(await r.text()).split("\\n");if(s.shift()!=="PA122")throw Error("Respons tidak sesuai");
 return s.map(line=>line.split(" ")[1])
 }
 const t=performance.now();await ping(0,a);
 if(!(await ping(1,b)).includes(a)||!(await ping(0,"-")).includes(b))throw Error("Pesan tidak sampai");
 out.textContent="Berhasil dua arah · 3 permintaan dalam "+Math.round(performance.now()-t)+" ms";
 }catch(e){out.textContent="Uji gagal · "+e.message}finally{btn.disabled=false}
};
</script></html>`;
export default {async fetch(req,env){
 const path=new URL(req.url).pathname;
 if(path==="/"&&req.method==="GET")return reply(page,200,"text/html");
 if(path!=="/v1")return reply("Tidak ditemukan",404);
 if(req.method!=="POST"||req.headers.get("sec-fetch-site")==="cross-site")return reply("POST only",405);
 const length=Number(req.headers.get("content-length"));
 if(length>9760)return reply("size",413);
 if(!req.body)return reply("size",400);
 const reader=req.body.getReader();let raw="",total=0;const decoder=new TextDecoder();
 for(;;){const {done,value}=await reader.read();if(done)break;total+=value.length;if(total>9760){await reader.cancel();return reply("size",413)}raw+=decoder.decode(value)}
 const parts=raw.split(" "),[arena,side,n,data]=parts;
 if(parts.length!==4||!/^[a-f0-9]{32}$/.test(arena)||!/^[01]$/.test(side)||!/^\d{1,15}$/.test(n)||!(data==="-"||/^[0-9A-Za-z+/]{39,9500}={0,2}$/.test(data)))return reply("format",400);
 try{
 const now=Date.now(),db=env.DB,ops=[];
 if(data!=="-"){
  ops.push(db.prepare("DELETE FROM packets WHERE id IN (SELECT id FROM packets WHERE until_ms<=? LIMIT 48)").bind(now));
  ops.push(db.prepare("INSERT INTO packets(arena,lane,until_ms,payload) SELECT ?,?,?,? WHERE (SELECT count(*) FROM packets WHERE arena=?)<416").bind(arena,+side,now+8000,data,arena));
 }
 ops.push(db.prepare("SELECT id,payload FROM packets WHERE arena=? AND lane=? AND id>? AND until_ms>? ORDER BY id LIMIT 48").bind(arena,1-Number(side),Number(n),now));
 let set=await db.batch(ops);
 if(data==="-"&&req.headers.get("x-pijar-wait")==="1"){
  for(const delay of [44,74,115]){
   if(set[0].results.length||req.signal?.aborted||Date.now()-now>500)break;
   await new Promise(done=>setTimeout(done,delay));
   if(req.signal?.aborted)break;
   set=await db.batch([db.prepare("SELECT id,payload FROM packets WHERE arena=? AND lane=? AND id>? AND until_ms>? ORDER BY id LIMIT 48").bind(arena,1-Number(side),Number(n),Date.now())]);
  }
 }
 if(data!=="-"&&set[1].meta.changes===0)return reply("busy",429);
 return reply("PA122"+set[set.length-1].results.map(p=>"\n"+p.id+" "+p.payload).join(""));
 }catch{return reply("Belum siap",503)}
}};
