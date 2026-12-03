/* Хранилище броней для приложения хостес: та же API, что у базы сайта, но данные лежат на этом устройстве. */
(function(){
 var KEY='hostess-db-v1',data={};
 try{data=JSON.parse(localStorage.getItem(KEY))||{}}catch(e){data={}}
 var cut=new Date();cut.setDate(cut.getDate()-90);cut=cut.toISOString().slice(0,10);
 for(var k in data)if(data[k]&&data[k].date&&data[k].date<cut)delete data[k];
 var subs=[];
 function copy(o){return JSON.parse(JSON.stringify(o))}
 function save(){try{localStorage.setItem(KEY,JSON.stringify(data))}catch(e){var er=new Error('quota');er.code='quota_exceeded';throw er}}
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
   set:function(o){return Promise.resolve().then(function(){data[id]=copy(o);save();changed()})},
   update:function(o){return Promise.resolve().then(function(){if(!data[id])throw new Error('not found');Object.assign(data[id],copy(o));save();changed()})},
   delete:function(){return Promise.resolve().then(function(){delete data[id];save();changed()})}}}};
 var user={can:function(){return Promise.resolve(true)},canEdit:function(){return Promise.resolve(true)}};
 window.claude={use:function(n){return Promise.resolve(n==='db'?db:n==='user'?user:null)}};
 try{localStorage.setItem('hp-open','1')}catch(e){}
})();
