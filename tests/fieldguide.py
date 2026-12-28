"""Responsive, searchable, single-file guide. No external scripts or analytics."""
from pathlib import Path
import re
def render(old):
    url='https://pijar-arena.workspace-tt-5801.chatgpt.site/'
    before,contents=old.split('<h2 id="siap">',1)
    hero=before[before.index('<figure>'):]
    check,rest=contents.split('<h2 id="main">',1)
    instructions,rest=rest.split('<h2>Jalur cepat dan grafik ping</h2>',1)
    connection,rest=rest.split('<h2 id="bidik">',1)
    aim,rest=rest.split('<h2 id="uji">',1)
    trial,rest=rest.split('<h2 id="cari">',1)
    data=rest.split('<main>')[1].split('</main>')[0]
    images=re.findall(r'<figure>.*?</figure>',data,re.S)
    if images:data=data.replace(images[0],'')
    data=data.replace('id="mode"','id="list-mode"').replace('id="skill"','id="list-skill"').replace('id="alat"','id="list-alat"')
    data=data.replace('<h2>32 skill</h2>','<h2>32 skill</h2>'+(''.join(images)))
    instructions=instructions.split('</h2>',1)[-1]
    aim=aim.split('</h2>',1)[-1]
    trial=trial.split('</h2>',1)[-1]
    contents={
      'main':('Buat ruang','01',instructions+hero),
      'bidik':('Kalibrasi','02',aim),
      'uji':('Uji bidik','03',trial),
      'ping':('Koneksi &amp; ping','04','<h2>Kurangi jeda saat bermain</h2><p>Kalau semua pemain berada di satu lapangan, coba <strong>Wi-Fi lokal</strong> melalui hotspot pribadi. Saat memakai Online, aktifkan hotspot sebelum membuat ruang dan pilih <strong>Gabung dengan QR</strong> di HP teman.</p>'+connection+'<p>Di jalur Pijar HTTPS, pembaruan status berkala dikirim terpisah dari antrean aksi. Hasil tetap bergantung pada jaringan. Uji web mengukur perjalanan satu permintaan ke perantara. Grafik di game mengukur waktu bolak-balik ke HP admin.</p><a class="link" href="https://pijar-lintas-4c55.workspace-tt-5801.chatgpt.site/">Buka uji ping web ↗</a>'),
      'siap':('Cek kesiapan','05','<h2>'+check),
    }
    nav=''.join('<a href="#'+k+'"><span>'+v[1]+'</span>'+v[0]+'</a>' for k,v in contents.items())
    sections=''.join('<section data-page="'+k+'" id="'+k+'">'+(('<h2>'+v[0]+'</h2>') if k not in ['siap','ping'] else '')+v[2]+'</section>' for k,v in contents.items())
    root=Path('tests')
    css=(root/'fieldguide.css').read_text();js=(root/'fieldguide.js').read_text()
    body='''<!doctype html><html lang="id"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="theme-color" content="#071522"><title>Panduan pemain • Pijar Arena 13.1</title><style>'''+css+'''</style></head><body id="atas">
<header><div class="frame"><a href="'''+url+'''" class="brand"><svg viewBox="0 0 108 108" width="39" height="39" aria-hidden="true"><circle cx="54" cy="54" r="54" fill="#061019"/><path fill="#24dbc7" d="M13 84L38 24H46L21 84Z"/><path fill="#cbff47" d="M27 84L52 24H85L92 35L80 61H56L62 47H70L74 38H62L43 84Z"/><path fill="white" d="M55 70H85L80 84H49Z"/></svg> PIJAR ARENA</a><a href="'''+url+'''">← Beranda</a></div></header>
<div class="frame"><div class="top"><div><small>PIJAR ARENA &nbsp; / &nbsp; 13.1</small><h1>Panduan pemain</h1></div><form role="search" id="form"><label for="q">Cari mode, skill, senjata, atau item</label><div class="find"><svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true"><circle cx="10" cy="10" r="7" fill="none" stroke="currentColor" stroke-width="2"/><path d="M15 15l6 6" stroke="currentColor" stroke-width="2"/></svg><input type="search" id="q" maxlength="90" placeholder="Coba rudal, asap, atau VIP" autocomplete="off"><button id="clear" type="button">Hapus</button></div></form></div>
<div class="layout"><nav aria-label="Bab panduan"><b>MULAI BERMAIN</b>'''+nav+'''<b>KATALOG</b><a href="#cari">Semua entri <span>99</span></a><a href="#mode">Mode <span>28</span></a><a href="#skill">Skill <span>32</span></a><a href="#alat">Alat &amp; event <span>39</span></a></nav>
<main>'''+sections+'''<section id="cari" data-page="cari"><div id="status"><output id="found" for="q" aria-live="polite">99 entri tersedia</output><button id="collapse" type="button">Buka semua</button></div><div class="categories"><a id="mode" href="#mode">Mode</a><a id="skill" href="#skill">Skill</a><a id="alat" href="#alat">Alat &amp; event</a></div>'''+data+'''</section>
<div id="forward"><a class="link" id="next" href="#bidik">Lanjut ke kalibrasi →</a></div>
</main></div><footer><span>SANSGAME STATION · Pijar Arena 13.1</span><a href="#atas">Kembali ke atas ↑</a></footer></div>
<script>'''+js+'''</script></body></html>'''
    assert body.count('<details>')==99
    return body
