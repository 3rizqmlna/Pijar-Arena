const $=id=>document.getElementById(id),entries=[...document.querySelectorAll("details")],checks=[...document.querySelectorAll(".cek input")];
const pages=[...document.querySelectorAll("[data-page]")],categories=["mode","skill","alat"],chapters=["main","bidik","uji","ping","siap","cari","mode","skill","alat"];
const nextTitle=["Kalibrasi arah","Uji bidik","Koneksi dan ping","Cek kesiapan","Telusuri katalog","Lihat mode","Lihat skill","Lihat alat dan event","Kembali ke awal"];
let active="main";
function periksa(){
 const n=checks.filter(e=>e.checked).length;
 $("bar").value=n;$("jumlah").textContent=n+" dari "+checks.length+" diperiksa";
 $("pesan").textContent=n===checks.length?"Semua langkah sudah kamu cek. Ulangi uji bidik jika susunan pemain berubah.":"Jika ada yang gagal, ulangi langkah itu sebelum menambah pemain.";
}
for(const e of checks)e.addEventListener("change",periksa);
$("ulang").onclick=()=>{for(const e of checks)e.checked=false;periksa()};periksa();
const norm=t=>t.normalize("NFKD").toLowerCase().trim().replace(/\s+/g," ");
function filter(){
 let q=norm($("q").value);if(q==="bom asap")q="asap";
 const cat=categories.includes(active)?active:"";
 $("cari").className=q?"searching":"";
 let count=0;
 for(const e of entries){
   const group=e.closest("article").id.slice(5);
   const label=norm(e.querySelector("b").textContent);
   e.hidden=Boolean(cat&&group!==cat)||!(norm(e.textContent).includes(q)||label.includes(q));
   e.open=Boolean(q)&&!e.hidden;
   if(!e.hidden)count++;
 }
 for(const block of document.querySelectorAll(".part,article"))block.hidden=!block.querySelector("details:not([hidden])");
 $("found").textContent=count?count+" entri"+(q?" sesuai":" tersedia"):"Tidak ditemukan. Coba kata lain.";
 $("collapse").hidden=!count;$("collapse").textContent=q?"Tutup semua":"Buka semua";
}
function show(key,query=""){
 if(!chapters.includes(key))key="main";
 active=query?"cari":key;$("q").value=query;
 const catalog=categories.includes(active)||active==="cari";
 for(const p of pages)p.hidden=p.id!==(catalog?"cari":active);
 for(const a of document.querySelectorAll('a[href^="#"]')){
   if(a.getAttribute("href")==="#"+active)a.setAttribute("aria-current","page");
   else a.removeAttribute("aria-current");
 }
 const idx=chapters.indexOf(active);$("next").href="#"+chapters[(idx+1)%chapters.length];
 $("next").textContent=nextTitle[idx]+" →";
 if(catalog)filter();
}
function readAddress(){
 const query=new URLSearchParams(location.search).get("q")||"";
 show(location.hash.slice(1)||(new URLSearchParams(location.search).has("q")?"cari":"main"),query.trim().slice(0,90));window.scrollTo(0,0);
}
function syncAddress(key,term="",replace=false){
 const address=(term?"?q="+encodeURIComponent(term):"")+"#"+key;
 try{history[replace?"replaceState":"pushState"](null,"",location.pathname+address)}catch(e){}
}
document.addEventListener("click",ev=>{
 const a=ev.target.closest('a[href^="#"]');if(!a||ev.metaKey||ev.ctrlKey||ev.shiftKey||ev.altKey)return;
 ev.preventDefault();const key=a.getAttribute("href").slice(1);
 if(key!=="atas"){syncAddress(key);show(key)}
 window.scrollTo(0,0);
});
window.addEventListener("popstate",readAddress);
$("collapse").onclick=()=>{
 const open=$("collapse").textContent==="Buka semua";
 for(const e of entries)if(!e.hidden)e.open=open;
 $("collapse").textContent=open?"Tutup semua":"Buka semua";
};
$("q").addEventListener("input",()=>{
 const q=$("q").value;show("cari",q);syncAddress("cari",q,true)
});
$("form").onsubmit=e=>{e.preventDefault();show("cari",$("q").value);syncAddress("cari",$("q").value,true);$("q").blur();window.scrollTo(0,0)};
$("clear").onclick=()=>{show("cari");syncAddress("cari","",true);$("q").focus()};
readAddress();
