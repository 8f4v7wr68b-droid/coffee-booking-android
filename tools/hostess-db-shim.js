/* Хранилище броней для приложения хостес: та же API, что у базы сайта, но данные лежат на этом устройстве. */
(function(){
 var KEY='hostess-db-v1',data={};
 try{data=JSON.parse(localStorage.getItem(KEY))||{}}catch(e){data={}}
 var cut=new Date();cut.setDate(cut.getDate()-90);cut=cut.toISOString().slice(0,10);
 for(var k in data)if(data[k]&&data[k].date&&data[k].date<cut)delete data[k];
 var subs=[];
 setTimeout(function(){for(var k in data)rem(k)},1500);
 function copy(o){return JSON.parse(JSON.stringify(o))}
 function save(){try{localStorage.setItem(KEY,JSON.stringify(data))}catch(e){var er=new Error('quota');er.code='quota_exceeded';throw er}}
 /* напоминание хостес за 2 часа до брони (мост AndroidApp в приложении) */
 function rem(id){var A=window.AndroidApp;if(!A||!A.remind)return;var d=data[id];
  try{if(!d||d.kind==='block'||(d.status!=='new'&&d.status!=='confirmed')||!/^\d{4}-\d{2}-\d{2}$/.test(d.date||'')||!/^\d{2}:\d{2}$/.test(d.time||'')){A.cancelReminder(id);return}
   var p=d.date.split('-'),t=d.time.split(':');var at=new Date(+p[0],p[1]-1,+p[2],+t[0],+t[1]).getTime()-2*3600e3;
   if(at<=Date.now()){A.cancelReminder(id);return}
   var g=+d.guests||1;
   A.remind(id,at,'Бронь в '+d.time+' · стол '+d.table,(d.name||'Гость')+', '+g+' '+(g%10===1&&g%100!==11?'гость':g%10>=2&&g%10<=4&&(g%100<10||g%100>=20)?'гостя':'гостей')+(d.phone?'. Тел. '+d.phone:'')+(d.comment?'. '+d.comment:''))}catch(e){}}
 function snapDoc(id,obj,pending){return{id:id,data:function(){return copy(obj)},metadata:{hasPendingWrites:!!pending}}}
 function emit(s,pending){var now=new Set(),docs=[],ch=[];
  for(var id in data){var d=data[id];if(d&&d[s.f]===s.v){now.add(id);var sd=snapDoc(id,d,pending);docs.push(sd);ch.push({type:s.ids.has(id)?'modified':'added',doc:sd})}}
  s.ids.forEach(function(id){if(!now.has(id))ch.push({type:'removed',doc:snapDoc(id,{},pending)})});
  s.ids=now;try{s.cb({docs:docs,metadata:{fromCache:false},docChanges:function(){return ch}})}catch(e){console.error(e)}}
 function changed(){subs.slice().forEach(function(s){if(s.live)emit(s,true)})}
 var db={
  collection:function(c){return{where:function(f,op,v){return{onSnapshot:function(cb){var s={f:f,v:v,cb:cb,ids:new Set(),live:true};subs.push(s);
   setTimeout(function(){if(s.live)emit(s,false)},0);
   return function(){s.live=false;subs=subs.filter(function(x){return x!==s})}}}}}},
  doc:function(path){var id=String(path).split('/').pop();return{
   set:function(o){return Promise.resolve().then(function(){data[id]=copy(o);save();rem(id);changed()})},
   update:function(o){return Promise.resolve().then(function(){if(!data[id])throw new Error('not found');Object.assign(data[id],copy(o));save();rem(id);changed()})},
   delete:function(){return Promise.resolve().then(function(){delete data[id];save();rem(id);changed()})}}}};
 var user={can:function(){return Promise.resolve(true)},canEdit:function(){return Promise.resolve(true)}};
 window.claude={use:function(n){return Promise.resolve(n==='db'?db:n==='user'?user:null)}};
 try{localStorage.setItem('hp-open','1')}catch(e){}
})();
