"""Собирает страницу приложения хостес из сайта брони.
python3 tools/build_hostess.py SITE_INDEX THREE_MIN_JS ORBIT_JS OUT"""
import sys, os
site, three, orbit, out = sys.argv[1:5]
here = os.path.dirname(os.path.abspath(__file__))
s = open(site, encoding='utf-8').read()
shim = open(os.path.join(here, 'hostess-db-shim.js'), encoding='utf-8').read()
def rep(old, new, count=1):
    global s
    assert s.count(old) == count, (old[:90], s.count(old))
    s = s.replace(old, new)

css = """
#hpOpen,#hpClose{display:none!important}
.hp-pane .hall{position:absolute;left:0;right:0;top:0;bottom:58px;height:auto;min-height:0;max-height:none;border-radius:0;box-shadow:none}
.hp-pane .hall .legend{display:none}
.hp-pane .hallbtns{top:10px;bottom:auto}
.hp.v3d #hpMap{visibility:hidden}
.hp:not(.v3d) .hp-pane .hall{display:none}
"""
rep('</style>', css + '</style>')
# офлайн: three.js внутри страницы
rep('<script src="https://cdn.jsdelivr.net/npm/three@0.147.0/build/three.min.js"></script>',
    '<script>' + shim + '</script>\n<script>' + open(three, encoding='utf-8').read() + '</script>')
rep('<script src="https://cdn.jsdelivr.net/npm/three@0.147.0/examples/js/controls/OrbitControls.js"></script>',
    '<script>' + open(orbit, encoding='utf-8').read() + '</script>')
# вкладка 3D-зал по умолчанию
rep('class="hp" id="hp"', 'class="hp v3d" id="hp"')
rep('data-v="map" class="on">Зал</button>', 'data-v="3d" class="on">3D-зал</button><button type="button" data-v="map">Схема</button>')
rep("view:'map'", "view:'3d'")
rep("$('hp').classList.toggle('list',hp.view==='list');", "$('hp').classList.toggle('list',hp.view==='list');$('hp').classList.toggle('v3d',hp.view==='3d');")
# схема и 3D перерисовываются вместе
rep("function renderMap(){", "function renderMap(){if(hall)hall.paint();")
# помощник 3D для хостес (вне initHall, там имя hp занято)
helper = r"""
const HP3={on:()=>document.body.classList.contains('hp-on'),
 sel:()=>{const e=LIVE.list(hp.date).find(x=>x.id===hp.sel);if(e)return e.table;return $('hpTable').classList.contains('show')?tOpen:null},
 st:n=>{const x=tState(n,mapMin());let lab='';if(x.s==='soon')lab='бронь '+x.e.time;else if(x.s==='in')lab=x.e.seatedAt&&live()?`в зале ${Math.max(0,Math.round((Date.now()-x.e.seatedAt)/60000))} мин`:'в зале';else if(x.s==='block')lab='закрыт';else if(x.next)lab='с '+x.next.time;return{s:x.s,lab}},
 seat:n=>pl(n,SEAT),
 name:{free:'свободен',soon:'скоро бронь',in:'гости в зале',block:'закрыт'}};
/* ---------- 3D-зал ---------- */"""
rep("/* ---------- 3D-зал ---------- */", helper)
rep("const col={free:'#4f8a5b',busy:'#9c948b',sel:'#e8a83a'}[state];",
    "const col={free:'#4f8a5b',busy:'#9c948b',sel:'#e8a83a',soon:'#d6912a',in:'#a2502f',block:'#6e6862'}[state];")
# подписи под номерами столов
paint_old = "function paint(){for(const t of tables){"
paint_new = r"""const labs=new Map(),labCache={};
 function labTex(s){if(labCache[s])return labCache[s];if(Object.keys(labCache).length>400)for(const k in labCache){labCache[k].dispose();delete labCache[k]}
  const cv=document.createElement('canvas');cv.width=256;cv.height=64;const x=cv.getContext('2d');if(s){x.font='600 30px Inter,sans-serif';const w=Math.min(250,x.measureText(s).width+28);
  x.fillStyle='rgba(255,255,255,.92)';x.beginPath();x.roundRect?x.roundRect(128-w/2,8,w,48,24):x.rect(128-w/2,8,w,48);x.fill();x.fillStyle='#2b1d14';x.textAlign='center';x.textBaseline='middle';x.fillText(s,128,33)}
  const t=new THREE.CanvasTexture(cv);labCache[s]=t;return t}
 for(const t of tables){const sp=new THREE.Sprite(new THREE.SpriteMaterial({map:labTex(''),depthTest:false,transparent:true}));sp.position.set(t.p[0],.72,t.p[2]);sp.scale.set(1.6,.4,1);sp.renderOrder=10;sp.visible=false;scene.add(sp);labs.set(t.num,sp)}
 function paint(){if(HP3.on()){for(const t of tables){const x=HP3.st(t.num);const m=marks.get(t.num);m.material.map=tex(t.num,x.s);m.material.opacity=1;m.material.needsUpdate=true;
   const l=labs.get(t.num);l.visible=!!x.lab;if(x.lab&&l.userData.s!==x.lab){l.userData.s=x.lab;l.material.map=labTex(x.lab);l.material.needsUpdate=true}}return}
  for(const l of labs.values())l.visible=false;
  for(const t of tables){"""
rep(paint_old, paint_new)
rep("tip.textContent=`Стол ${t.num} · ${t.seats} ${pl(t.seats,SEAT)} · ${busy(t)?'занят':'свободен'}`",
    "tip.textContent=`Стол ${t.num} · ${t.seats} ${HP3.seat(t.seats)} · ${HP3.on()?HP3.name[HP3.st(t.num).s]:busy(t)?'занят':'свободен'}`")
rep("if(t){choose(t.num,false);if(st.table===t.num)focus(t)}",
    "if(t){if(HP3.on()){focus(t);openTable(t.num);return}choose(t.num,false);if(st.table===t.num)focus(t)}")
rep("orbit.update();\n", "orbit.update();const SN=HP3.on()?HP3.sel():st.table;\n")
rep("const on=n===st.table;", "const on=n===SN;")
rep("const tgt=(hover&&hover.num===n)||n===st.table?.95:.7;", "const tgt=(hover&&hover.num===n)||n===SN?.95:.7;")
rep("m.position.y=1.35+(n===st.table?", "m.position.y=1.35+(n===SN?")
# 3D-зал переезжает в панель хостес
rep("if(hasGL&&THREE.OrbitControls){try{hall=initHall()}", "$('hpPaneMap').prepend($('hall'));\nif(hasGL&&THREE.OrbitControls){try{hall=initHall()}")
rep("<title>", "<title>Хостес · ") if s.count("<title>") == 1 else None
open(out, 'w', encoding='utf-8').write(s)
print('ok', len(s))
