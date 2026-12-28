import re,html,base64,struct,subprocess,json
from pathlib import Path
s=Path('tmp/Pijar-Arena-13.1-Panduan.html').read_text()
ids=re.findall(' id="([^"]+)"',s)
assert len(ids)==len(set(ids))
for target in re.findall('href="#([^"]+)"',s):assert target in ids
images=re.findall('src="data:image/png;base64,(.*?)"',s)
assert len(images)==8
for image in images:
 blob=base64.b64decode(image,validate=True)
 assert struct.unpack(">II",blob[16:24])==(800,360) and b'IEND' in blob[-12:]
rows=[]
for category,block in re.findall(r'<article id="list-(\w+)">(.*?)</article>',s,re.S):
 for d in re.findall('<details>(.*?)</details>',block,re.S):
    rows.append([category,html.unescape(re.sub('<.*?>',' ',d)),html.unescape(re.search(r'<b>(.*?)</b>',d)[1])])
assert len(rows)==99 and len({x[1] for x in rows})==99 and s.count('type="checkbox"')==5
assert [sum(e[0]==k for e in rows) for k in ['mode','skill','alat']]==[28,32,39]
code='''let entriesRaw='''+json.dumps(rows)+''';
const rows=entriesRaw.map(([id,textContent,name])=>({textContent,closest:()=>({id:"list-"+id}),querySelector:()=>({textContent:name})}));
const boxes=Array.from({length:5},()=>({addEventListener(){}})),items={},pageList=['main','cari','ping','siap','bidik','uji'].map(id=>({id}));
const location={pathname:"/panduan.html",search:"",hash:""},history={pushState(){},replaceState(){}},window={addEventListener(){},scrollTo(){}};
const document={querySelectorAll:s=>s==="details"?rows:s===".cek input"?boxes:s==="[data-page]"?pageList:[],getElementById:id=>items[id]??(items[id]={value:"",addEventListener(){},focus(){}}),addEventListener(){}};
'''+s.split("<script>")[1].split("</script>")[0]+'''
for(let c of boxes)c.checked=true;periksa();if(items.bar.value!==5)throw Error('cek');items.ulang.onclick();if(items.bar.value!==0)throw Error('reset');
for(let term of ['bom asap','Rudal','Hunter Sense','Spy hunt','Team Deathmatch','Estafet Pijar','Free for All','EMP','Moving Hill','Supply Run','Blackout','Juggernaut Relay','One in the Chamber','Recon','Support','xxxx']){
 show('cari',term);const count=rows.filter(e=>!e.hidden&&e.open).length;
 if((count===0)!==(term==='xxxx'))throw Error(term);
}
for(const [key,total] of [["mode",28],["skill",32],["alat",39],["cari",99]]){
 show(key);if(rows.filter(e=>!e.hidden).length!==total)throw Error(key);
}
items.collapse.onclick();if(!rows.every(e=>e.open))throw Error('expand');
items.clear.onclick();if(!rows.every(e=>!e.hidden&&!e.open))throw Error('reset');
console.log("PASS 99 entries, 8 simulations, navigation, expand/reset, filters and checklist");
'''
subprocess.run(['node','-e',code],check=True)
