/* ---------- Visualizzatore, dettagli, video ---------- */
S.viewer={dk:1,cls:'vw',r:({id,priv})=>`<div class="vbg" data-media style="position:absolute;inset:0;background:transparent;touch-action:none;overflow:hidden"><div class="vbk" style="position:absolute;inset:0;background:#0B0908;will-change:opacity"></div><div class="vtrk" style="position:absolute;inset:0;will-change:transform">${[0,1,2,3,4,5].map(()=>`<div class="vfr" style="position:absolute;inset:0;overflow:hidden;will-change:transform;visibility:hidden"><div class="vz" style="position:absolute;inset:0;transform-origin:0 0"><div class="vimg ph" style="position:absolute;left:0;top:0;width:100%;height:100%"></div></div><span class="vply" aria-hidden="true" style="position:absolute;left:50%;top:50%;width:84px;height:84px;margin:-42px 0 0 -42px;border-radius:30px;background:var(--fav);color:var(--onfav);display:none;align-items:center;justify-content:center;box-shadow:0 8px 24px rgba(0,0,0,.4)">${ic('play_arrow',1,'font-size:44px')}</span></div>`).join('')}</div></div>
<header style="position:absolute;left:0;right:0;top:0;z-index:6;display:flex;align-items:center;padding:20px 12px 12px;gap:8px"><button class="ibtn pl" data-a="back" aria-label="Indietro" style="flex:none">${ic('arrow_back')}</button>
<div class="pl" style="border-radius:24px;height:48px;padding:0 18px;display:flex;flex-direction:column;justify-content:center"><b class="emph vt1" style="font-size:16px;line-height:20px;white-space:nowrap"></b><span class="vt2" style="font-size:12px;line-height:16px;color:var(--ink2);white-space:nowrap"></span></div><span style="flex:1"></span>
<button class="ibtn pl" data-a="info" aria-label="Dettagli della foto">${ic('info')}</button></header>
<div class="strip" style="position:absolute;left:0;right:0;bottom:112px;height:68px;overflow:hidden;z-index:5"><div class="str" style="position:absolute;left:0;bottom:4px;display:flex;gap:4px;align-items:flex-end;will-change:transform"></div></div>
<div role="toolbar" style="position:absolute;left:16px;right:16px;bottom:28px;height:68px;background:var(--s3);border-radius:34px;display:flex;align-items:center;gap:4px;padding:0 8px;z-index:6">
<button class="ibtn" data-a="vshare" aria-label="Condividi" style="color:var(--lime)">${ic('share')}</button>
<button class="btn" data-a="vedit" style="flex:1;height:52px;border-radius:26px;background:var(--peach);color:var(--onpeach);font-size:16px">${ic('tune')}Modifica</button>
<button class="btn vfav" data-a="vfav" style="width:56px;height:56px;position:relative"></button>
<button class="ibtn" data-a="vdel" aria-label="Sposta nel cestino" style="color:var(--err)">${ic('delete')}</button><button class="ibtn" data-a="vmore" aria-label="Altre azioni">${ic('more_vert')}</button></div>`,
 m(el,p,o){el.style.background='transparent';const V=el._V={tx:0,fx:0,fy:0,p:0,zs:1,zx:0,zy:0};el._ip=ipanel($('.vbg',el),()=>stack[stack.length-1].p.id,()=>vr(el));vset(el,p.id);
  const bg=$('.vbg',el),pt=new Map();let s=null,mode=null,hist=[],lastTap=0,d0=0,m0,z0,base;
  const nb=d=>el._L&&el._L[el._cur+d];let tg=null;
  const Wd=()=>scr.offsetWidth+24,Wf=()=>bg.clientWidth,Hf=()=>bg.clientHeight;
  const loc=e=>{const r=bg.getBoundingClientRect(),k=r.width/bg.offsetWidth;return[(e.clientX-r.left)/k,(e.clientY-r.top)/k]};
  const rub=(v,lo,hi)=>v<lo?lo-(lo-v)*.35:v>hi?hi+(v-hi)*.35:v;
  const bnd=sc=>{const b=el._box||{x:0,y:0,w:Wf(),h:Hf()},W=Wf(),H=Hf(),ax=sc*b.w<=W?[(W-sc*b.w)/2-sc*b.x,(W-sc*b.w)/2-sc*b.x]:[W-sc*(b.x+b.w),-sc*b.x],ay=sc*b.h<=H?[(H-sc*b.h)/2-sc*b.y,(H-sc*b.h)/2-sc*b.y]:[H-sc*(b.y+b.h),-sc*b.y];return{x:ax,y:ay}};
  const clampZ=(sc,x,y)=>{const B=bnd(sc);return{zs:sc,zx:Math.min(B.x[1],Math.max(B.x[0],x)),zy:Math.min(B.y[1],Math.max(B.y[0],y))}};
  const vel=()=>{const n=performance.now(),h=hist.filter(x=>n-x[2]<100);if(h.length<2)return[0,0];const a=h[0],b=h[h.length-1],dt=Math.max(16,b[2]-a[2]);return[(b[0]-a[0])/dt,(b[1]-a[1])/dt]};
  bg.onpointerdown=e=>{if(e.target.closest('.ipan'))return;tg=e.target;pt.set(e.pointerId,loc(e));try{bg.setPointerCapture(e.pointerId)}catch(_){}sprStop(V);sprStop(el._ip.I);if(el._jump)vjEnd(el);
   if(pt.size==2){const v=[...pt.values()];d0=Math.hypot(v[0][0]-v[1][0],v[0][1]-v[1][1]);m0=[(v[0][0]+v[1][0])/2,(v[0][1]+v[1][1])/2];z0={...V};mode='pinch';return}
   if(pt.size>2)return;s=loc(e);base={...V};mode=null;hist=[[...s,performance.now()]]};
  bg.onpointermove=e=>{if(!pt.has(e.pointerId))return;pt.set(e.pointerId,loc(e));const q=loc(e);hist.push([...q,performance.now()]);if(hist.length>6)hist.shift();
   if(mode=='pinch'){if(pt.size<2)return;const v=[...pt.values()],d=Math.hypot(v[0][0]-v[1][0],v[0][1]-v[1][1]),m=[(v[0][0]+v[1][0])/2,(v[0][1]+v[1][1])/2];let sc=z0.zs*d/d0;sc=sc<1?1-(1-sc)*.5:sc>4?4+(sc-4)*.3:sc;
    const cx=(m0[0]-z0.zx)/z0.zs,cy=(m0[1]-z0.zy)/z0.zs;V.zs=sc;V.zx=m[0]-sc*cx;V.zy=m[1]-sc*cy;V.p=sc<1?Math.min(.6,(1-sc)*1.2):0;vr(el);return}
   if(!s||mode=='done')return;const dx=q[0]-s[0],dy=q[1]-s[1];
   if(!mode){if(Math.hypot(dx,dy)<8)return;const ipv=el._ip.I.ip;if(ipv>.01){mode=Math.abs(dy)>Math.abs(dx)?'ip':'done';if(mode=='ip')el._ip.start(s[1])}else if(base.zs>1.01)mode='pan';else if(dy<0&&Math.abs(dy)>Math.abs(dx)*1.2&&Math.abs(base.tx)<4&&!base.fy){mode='ip';el._ip.start(s[1])}else{mode=Math.abs(dx)>Math.abs(dy)*1.2||Math.abs(base.tx)>=4?'h':dy>0||base.fy>0?'d':'u';if(mode=='d'){peekOpen(el);if(!base.p)SS(el._f0,'transformOrigin',`${s[0]}px ${s[1]}px`)}}}
   if(mode=='ip'){el._ip.move(q[1]);return}
   if(mode=='pan'){const B=bnd(V.zs);V.zx=rub(base.zx+dx,B.x[0],B.x[1]);V.zy=rub(base.zy+dy,B.y[0],B.y[1])}
   else if(mode=='h'){let t=base.tx+dx;if((t>0&&!nb(-1))||(t<0&&!nb(1)))t=t*.3;V.tx=t}
   else if(mode=='d'){V.fx=base.fx+dx;V.fy=Math.max(-40,base.fy+dy);V.p=Math.min(1,Math.max(0,V.fy)/520)}
   else V.fy=dy*.3;
   vr(el)};
  const end=e=>{if(!pt.has(e.pointerId))return;const was=pt.size;pt.delete(e.pointerId);
   if(mode=='pinch'){if(was!=2)return;if(V.zs<.8){mode='done';return dragClose(el,0,0)}let sc=Math.min(4,Math.max(1,V.zs));const cx=(m0[0]-V.zx)/V.zs,cy=(m0[1]-V.zy)/V.zs;
    sprA(V,sc==1?{zs:1,zx:0,zy:0,p:0,tx:0}:{...clampZ(sc,V.zx+(V.zs-sc)*cx,V.zy+(V.zs-sc)*cy),p:0,tx:0},{up:()=>vr(el)});mode='done';return}
   if(was!=1||!s)return;const q=loc(e),dx=q[0]-s[0],dy=q[1]-s[1],[vx,vy]=vel(),m=mode;s=null;mode=null;
   if(!m){if(Math.abs(V.tx)>.5)sprA(V,{tx:0},{...MS.pg,up:()=>vr(el)});if(tg&&tg.closest('.vply')&&V.zs<1.05){tg=null;go('video',{id:el._L[el._cur]});return}const n=Date.now();if(n-lastTap<300){lastTap=0;sprA(V,V.zs>1.05?{zs:1,zx:0,zy:0}:clampZ(2.5,q[0]*(1-2.5),q[1]*(1-2.5)),{up:()=>vr(el)})}else lastTap=n;return}
   if(m=='done'){if(Math.abs(V.tx)>.5)sprA(V,{tx:0},{...MS.pg,up:()=>vr(el)});return}if(m=='ip'){el._ip.end();return}
   if(m=='pan'){V._v={zx:vx*1000,zy:vy*1000};sprA(V,clampZ(V.zs,V.zx+vx*180,V.zy+vy*180),{up:()=>vr(el),k:120,z:1});return}
   if(m=='h'){const W=el._W2,proj=V.tx+vx*200;let d=Math.max(-2,Math.min(2,Math.round(-proj/W)));d=Math.max(-el._cur,Math.min(el._L.length-1-el._cur,d));V._v={tx:vx*1000};
    /* l'indice cambia SUBITO al rilascio: il movimento continua dalla posizione attuale e un nuovo gesto lo può riprendere in qualsiasi momento */
    if(d)vshift(el,d);sprA(V,{tx:0},{...MS.pg,up:()=>vr(el)});return}
   if(m=='d'){if(dy>110||vy>.55)return dragClose(el,vx,vy);V._v={fx:vx*1000,fy:vy*1000};sprA(V,{fx:0,fy:0,p:0,tx:0},{...MS.ds,up:()=>vr(el),done:peekCancel});return}
   V._v={fy:vy*1000};sprA(V,{fy:0,tx:0},{up:()=>vr(el)});if(dy<-70)A.info()};
  bg.onpointerup=end;bg.onpointercancel=end;prePeek(el)}};
const arOf=x=>x.v?16/9:x.s||x.doc?9/19.5:(x.e||['ritratto','cane','gatto'].includes(x.ph))?3/4:x.ph=='fiori'?1:4/3;
function fitIm(im,x,W,H){const a=arOf(x),w=Math.min(W,H*a),h=w/a,b={x:(W-w)/2,y:(H-h)/2,w,h};Object.assign(im.style,{left:b.x+'px',top:b.y+'px',width:w+'px',height:h+'px'});return b}
function vc(el){if(el._c&&el._c.trk.isConnected)return el._c;return el._c={trk:$('.vtrk',el),hd:$$('header',el),bars:$$('.strip,[role=toolbar]',el),str:$('.str',el),bk:$('.vbk',el),W:scr.offsetWidth}}
/* scrive uno stile solo se il valore cambia: niente invalidazioni inutili a ogni fotogramma */
const SS=(x,p,v)=>{if(!x)return;if(x._s===undefined)x._s={};if(x._s[p]!==v){x._s[p]=v;x.style[p]=v}};
const thSt=(on,j,ai)=>`transform:${on?'scale(1.444,1.25)':`translate3d(${j<ai?-14:14}px,0,0)`};border-radius:${on?'9.7px / 11.2px':'6px'};opacity:${on?1:.7};outline-color:${on?'var(--fav)':'transparent'}`;
function thSet(t,id){const hs=t._th||(t._th=$$('.th',t)),ai=hs.findIndex(h=>h.dataset.id==id);hs.forEach((h,j)=>{const on=j==ai;SS(h,'transform',on?'scale(1.444, 1.25)':`translate3d(${j<ai?-14:14}px, 0px, 0px)`);SS(h,'borderRadius',on?'9.7px / 11.2px':'6px');SS(h,'opacity',on?'1':'0.7');SS(h,'outlineColor',on?'var(--fav)':'transparent')})}
function vr(el){const V=el._V,f=el._f0;if(!f)return;const c=vc(el),W=el._W2,ip=el._ip?Math.min(1,el._ip.I.ip):0,b=el._box||{h:500,y:172},FH=el._FH,PH=el._ip?el._ip.PH:540,A=Math.max(120,FH-PH-84-16),si=1+(Math.min(1,A/b.h)-1)*ip,ty=-ip*(FH/2-(84+A/2));
  SS(c.trk,'transform',`translate3d(${V.tx.toFixed(2)}px,0,0)`);
  for(const g of el._fr)if(g!==f&&g._i!=null)SS(g,'transform',`translate3d(${g._off}px,0,0)`);
  const sc=(1-V.p*.5)*si;if(ip>.001&&!V.p)SS(f,'transformOrigin','50% 50%');SS(f,'transform',`translate3d(${(f._off+V.fx).toFixed(2)}px,${(V.fy+ty).toFixed(2)}px,0) scale(${sc.toFixed(4)})`);SS(f,'borderRadius',(V.p*36/sc).toFixed(1)+'px');
  const rq=Math.round(ip*8)*2;if(rq!==f._im._rq){f._im._rq=rq;f._im.style.borderRadius=(rq/Math.max(.2,sc*V.zs)).toFixed(1)+'px'}
  SS(f._vz,'transform',`translate(${V.zx.toFixed(2)}px,${V.zy.toFixed(2)}px) scale(${V.zs.toFixed(4)})`);
  SS(c.bk,'opacity',Math.max(0,1-V.p*1.6).toFixed(3));const co=Math.max(0,1-V.p*4),cs=co.toFixed(3);c.hd.forEach(x=>SS(x,'opacity',cs));const cb=Math.max(0,co-ip*2.5),bs=cb.toFixed(3),pe=cb<.5?'none':'';c.bars.forEach(x=>{SS(x,'opacity',bs);SS(x,'pointerEvents',pe)});
  SS(c.str,'transform',`translate3d(${(c.W/2-((el._cur-(V.tx/W)*(el._span||1))*40+18)).toFixed(2)}px,0,0)`)}
/* ---- scorrimento continuo: 6 frame riciclati attorno all'elemento attuale ---- */
const VN=[-2,-1,0,1,2];
function frSet(el,f,j){const y=P(el._L[j]);f._i=j;f._im.className='vimg ph ph-'+y.ph;f._im.style.filter=y.fx||'';f._im.style.borderRadius='';f._im._rq=null;f._b=fitIm(f._im,y,el._FW,el._FH);f._pl.style.display=y.v?'flex':'none';f._s=undefined;f.style.borderRadius='';f.style.transformOrigin='';f._vz._s=undefined;f._vz.style.transform=''}
function vlay(el,keep){const cur=el._cur,L=el._L,need=[];for(const k of VN){const j=cur+k;if(j>=0&&j<L.length)need.push(j)}
  const has=new Set(el._fr.filter(f=>f!==keep&&need.includes(f._i)).map(f=>f._i)),free=el._fr.filter(f=>f!==keep&&!need.includes(f._i));
  for(const j of need)if(!has.has(j)){const f=free.shift();f&&frSet(el,f,j)}
  free.forEach(f=>{f._i=null});
  el._fr.forEach(f=>{if(f!==keep&&f._i!=null)f._off=(f._i-cur)*el._W2;const v=f._i!=null?'':'hidden';if(f.style.visibility!==v)f.style.visibility=v});
  el._f0=el._fr.find(f=>f!==keep&&f._i===cur);el._box=el._f0&&el._f0._b}
function vrel(f){if(!f)return;f._s=undefined;f.style.borderRadius='';f.style.transformOrigin='';f._im.style.borderRadius='';f._im._rq=null;f._vz._s=undefined;f._vz.style.transform=''}
function vshift(el,d,jump){const V=el._V,j=el._cur+d;if(!d||j<0||j>=el._L.length)return false;const old=el._f0,s=Math.sign(d);
  el._cur=j;const id=el._L[j];stack[stack.length-1].p.id=id;el.dataset.pid=id;
  V.tx+=(jump?s:d)*el._W2;el._span=jump?Math.abs(d):1;el._jump=jump?old:null;
  Object.assign(V,{fx:0,fy:0,p:0,zs:1,zx:0,zy:0});vrel(old);
  vlay(el,jump?old:null);if(jump&&old){old._off=-s*el._W2;el._fr.forEach(f=>{if(f!==old&&f!==el._f0)f.style.visibility='hidden'})}
  vHi(el,id);vfav(el,P(id));save();if(el._ip&&el._ip.I.ip>.01)el._ip.fill();vr(el);return true}
function vjEnd(el){if(!el._jump)return;const k=el._jump;el._jump=null;el._span=1;el._V.tx=0;k._i=null;vlay(el);vr(el)}
function vHi(el,id){thSet($('.str',el),id);
  const x=P(id);if(el._hi!=id){el._hi=id;[$('.vt1',el),$('.vt2',el)].forEach(t2=>t2.animate([{opacity:1},{opacity:0,offset:.4},{opacity:1}],{duration:340}));setTimeout(()=>{if(el._hi!=id)return;$('.vt1',el).textContent=x.d=='d15'?'Oggi':DAY[x.d][0];$('.vt2',el).innerHTML=`${HOUR[x.d]} · ${esc(x.pl||'Questo telefono')}${x.s?'':' · <b style="color:var(--acc)">HDR</b>'}`},130)}}
function goTo(el,id){const V=el._V,n=el._L.indexOf(id)-el._cur;if(!n||el._L.indexOf(id)<0)return;sprStop(V);if(el._jump)vjEnd(el);
  if(RM)return vset(el,id);const jump=Math.abs(n)>2;vshift(el,n,jump);sprA(V,{tx:0},{...MS.ds,up:()=>vr(el),done:()=>{if(el._jump){el._jump._i=null;el._jump=null;el._span=1;vlay(el);vr(el)}}})}
let PK=null;
const idle=f=>window.requestIdleCallback?requestIdleCallback(f,{timeout:800}):setTimeout(f,1);
/* prepara in anticipo (nascosta) la pagina sotto il visualizzatore: il trascinamento per chiudere parte senza costruire la griglia */
function prePeek(el){if(RM)return;setTimeout(()=>idle(()=>{if(PK&&!PK.isConnected)PK=null;const e=stack[stack.length-2];if(!PK&&el.isConnected&&view.lastElementChild===el&&e&&['foto','adet'].includes(e.id))peekOpen(el,1)}),700)}
function peekOpen(el,pre){if(PK&&!PK.isConnected)PK=null;if(PK){if(!pre)PK.style.visibility='';return}if(stack.length<2||RM)return;const e=stack[stack.length-2];PK=mk(e);if(pre)PK.style.visibility='hidden';view.insertBefore(PK,el);common(PK);S[e.id].m&&S[e.id].m(PK,e.p,{});const c=$('.sc',PK);if(c&&e.sy){c.scrollTop=e.sy;c.dispatchEvent(new Event('scroll'))}}
function peekCancel(){if(!PK)return;if(PK.isConnected)PK.style.visibility='hidden';else PK=null}
function dragClose(el,vx,vy){sprStop(el._V);const f=el._f0,fr=f.style.transform||'none',bg=$('.vbg',el);
  peekOpen(el);if(!PK){back();return}
  const pk=PK;PK=null;stack.pop();st.nav=stack;save();$('#jump').value=pk.dataset.id;syncNav(pk.dataset.id);
  const c=$(`.cw[data-id="${el.dataset.pid}"]`,pk);let to=`${fr} translate(${vx*120}px,${120+vy*120}px) scale(.4)`;
  f.animate([{transform:fr,opacity:1},{transform:to,opacity:0}],{duration:260,easing:EM,fill:'forwards'});const bk=$('.vbk',el);bk.animate([{opacity:getComputedStyle(bk).opacity},{opacity:0}],{duration:200,fill:'forwards'});
  $$('header,.strip,[role=toolbar]',el).forEach(x=>x.style.opacity=0);setTimeout(()=>el.remove(),270)}
const sOff=(el,i)=>scr.offsetWidth/2-(i*40+18);
function stripSet(el,L2,i,id){const t=$('.str',el);if(t.dataset.n!=L2.join()){t.dataset.n=L2.join();t._th=null;t.innerHTML=L2.map((j,k)=>`<div class="ph ph-${P(j).ph} th" data-a="vgo" data-id="${j}" style="flex:none;width:36px;height:48px;outline:2px solid transparent;outline-offset:2px;transform-origin:50% 100%;transition:transform .38s cubic-bezier(.2,0,0,1),border-radius .38s,opacity .3s,outline-color .3s;${thSt(j==id,k,i)}"></div>`).join('')}
  else thSet(t,id);
  el._si=i;t._s=undefined;t.style.transform=`translate3d(${sOff(el,i)}px,0,0)`}
function vset(el,id){const p=stack[stack.length-1].p,L=el._L=p.list||[id];p.id=id;el.dataset.pid=id;save();const x=P(id);el._cur=Math.max(0,L.indexOf(id));
  if(!el._fr){el._fr=$$('.vfr',el);el._fr.forEach(f=>{f._vz=$('.vz',f);f._im=$('.vimg',f);f._pl=$('.vply',f)})}
  const bgE=$('.vbg',el);el._FW=bgE.clientWidth;el._FH=bgE.clientHeight;el._W2=scr.offsetWidth+24;el._c=null;el._jump=null;el._span=1;
  const V=el._V;if(V){sprStop(V);Object.assign(V,{tx:0,fx:0,fy:0,p:0,zs:1,zx:0,zy:0});V._v={}}
  el._fr.forEach(f=>{f._i=null;f._off=0});vlay(el);
  if(el._ip&&el._ip.I.ip>.01)el._ip.fill();el._hi=id;
  $('.vt1',el).textContent=x.d=='d15'?'Oggi':DAY[x.d][0];$('.vt2',el).innerHTML=`${HOUR[x.d]} · ${esc(x.pl||'Questo telefono')}${x.s?'':' · <b style="color:var(--acc)">HDR</b>'}`;
  stripSet(el,L,el._cur,id);V&&vr(el);
  vfav(el,x)}
function vfav(el,x){const b=$('.vfav',el);b.style.transition='clip-path .45s var(--fx),background .3s,scale .2s';b.className='btn vfav '+(x.f?'s-sun':'s-circle');b.style.background=x.f?'var(--fav)':'var(--s4)';b.style.color=x.f?'var(--onfav)':'var(--ink)';b.innerHTML=ic('favorite',x.f);b.setAttribute('aria-label',x.f?'Rimuovi dai preferiti':'Aggiungi ai preferiti');b.setAttribute('aria-pressed',x.f)}
S.info={dk:1,r:({id})=>{const x=P(id),ppl=x.tg.filter(t=>PEOPLE[t]);return `<div style="position:absolute;inset:0;background:#0B0908"></div><div class="ph ph-${x.ph}" style="position:absolute;left:75px;top:24px;width:240px;height:200px;border-radius:28px;${x.fx?'filter:'+x.fx:''}"></div>
${HP('back','close','Chiudi dettagli','hl')}
<section class="isheet" style="position:absolute;left:0;right:0;top:240px;bottom:0;background:var(--s1);border-radius:32px 32px 0 0;padding:10px 16px 0;display:flex;flex-direction:column;gap:12px;overflow:auto">
<span class="grab"></span>
${infoBody(id)}</section>`},
 m(el,p){ibind(el,p.id)}};
function infoBody(id){const x=P(id),ppl=x.tg.filter(t=>PEOPLE[t]);return `<label class="inp" style="height:48px">${ic('edit_note')}<input id="desc" placeholder="Aggiungi una descrizione…" value="${esc(st.desc[id]||'')}"></label>
<div class="grp"><div class="row">${ic('photo_camera',0,'color:var(--pri)')}<div><b>${x.s?'Screenshot di sistema':'Pixel 10 Pro · Grandangolo'}</b><small>${x.s?'1080 × 2400':'f/1.7 · 1/240 s · ISO 64 · 6,9 mm'}</small></div></div>
<div class="row">${ic(x.v?'movie':'image',0,'color:var(--lime)')}<div><b>${x.v?'PXL_202612':'PXL_202612'}${x.d.slice(1).padStart(2,'0')}_${HOUR[x.d].replace(':','')}13.${x.v?'mp4':'jpg'}</b><small>${x.v?'4K · 60 fps · '+x.mb+' MB':'12,5 MP · 4080 × 3072 · '+String(x.mb).replace('.',',')+' MB'}</small></div></div>
<div class="row">${ic('folder',0,'color:var(--vio)')}<div><b>Memoria interna › DCIM › ${x.s?'Screenshots':'Camera'}</b><small>Solo su questo telefono</small></div></div></div>
<div style="display:flex;flex-direction:column;gap:8px"><h2 style="margin:0;font-size:14px;font-weight:600;color:var(--ink2)">Persone <span style="font-size:12px;font-weight:500;color:var(--ink3)">· riconosciute sul dispositivo</span></h2>
<div class="ppl" style="display:flex;gap:14px;align-items:center">${ppl.map(t=>`<button data-a="person" data-v="${t}" style="display:flex;flex-direction:column;align-items:center;gap:4px;background:none;border:0;padding:0;font:12px 'Roboto Flex'"><div class="ph ph-${PEOPLE[t][1]} s-flower" style="width:52px;height:52px;filter:${PEOPLE[t][2]||'none'}"></div>${PEOPLE[t][0]}</button>`).join('')}
<button data-a="nameP" style="display:flex;flex-direction:column;align-items:center;gap:4px;background:none;border:0;color:var(--acc);font:12px 'Roboto Flex';padding:0"><span class="s-flower" style="width:52px;height:52px;background:var(--s4);display:flex;align-items:center;justify-content:center">${ic('person_add')}</span>Dai un nome</button></div></div>
${x.pl?`<div style="display:flex;gap:10px;align-items:stretch;padding-bottom:24px"><div role="img" data-a="toMap" data-v="${esc(x.pl)}" aria-label="Mappa con la posizione dello scatto" style="width:128px;height:96px;border-radius:20px;position:relative;overflow:hidden;background:linear-gradient(160deg,#3a4a5a 0 38%,#2a3d52 38% 100%);flex:none"><span style="position:absolute;left:-10px;top:30px;width:160px;height:3px;background:#6b7c8e;transform:rotate(-12deg)"></span><span style="position:absolute;left:50px;top:-10px;width:3px;height:120px;background:#6b7c8e;transform:rotate(18deg)"></span><span class="s-cookie9" style="position:absolute;left:50px;top:26px;width:30px;height:30px;background:var(--fav);display:flex;align-items:center;justify-content:center;color:var(--onfav)">${ic('photo_camera',1,'font-size:18px')}</span></div>
<div style="flex:1;display:flex;flex-direction:column;justify-content:center;gap:6px"><span style="font-size:15px;font-weight:600">${esc(x.pl)}</span><span style="font-size:13px;color:var(--ink3)">Mappa offline salvata sul telefono</span><button class="btn" data-a="rmPos" style="align-self:flex-start;height:36px;padding:0 12px;border-radius:18px;background:transparent;border:1px solid var(--ol);font-size:13px">Rimuovi posizione</button></div></div>`:`<div style="font-size:13px;color:var(--ink3);padding-bottom:24px;display:flex;gap:8px;align-items:center">${ic('location_off')}Nessuna posizione salvata in questa foto</div>`}`}
function ibind(el,id){const d=$('#desc',el);d&&(d.oninput=e=>{st.desc[id]=e.target.value;save()});$$('.ppl>*',el).forEach((a,i)=>an(a,[{transform:'scale(.4)',opacity:0},{transform:'none',opacity:1}],{delay:120+i*40,fill:'backwards',easing:SP.f}))}

function ipanel(el,getId,onR){const H0=el.clientHeight||scr.offsetHeight,PH=Math.round(Math.min(540,Math.max(300,H0-250))),EX=90,pn=document.createElement('section');pn.className='ipan';pn.setAttribute('aria-label','Dettagli');
  pn.style.cssText=`position:absolute;left:0;right:0;bottom:-${EX}px;height:${PH+EX}px;z-index:7;background:var(--s1);color:var(--ink);border-radius:32px 32px 0 0;padding-top:10px;display:flex;flex-direction:column;overflow:hidden;touch-action:none;will-change:transform;visibility:hidden;transform:translate3d(0,${PH+40}px,0);box-shadow:0 -10px 30px rgba(0,0,0,.35)`;el.append(pn);
  const I={ip:0};let hist=[],b0=0,y0=0,scl=false,lastV=-1;
  const fill=()=>{const id=getId();pn.innerHTML=`<span class="grab" style="flex:none"></span><div class="ipc" style="flex:1;min-height:0;overflow-y:auto;overscroll-behavior:contain;scrollbar-width:none;display:flex;flex-direction:column;gap:12px;padding:0 16px ${EX+8}px">${infoBody(id)}</div>`;ibind(pn,id);const c=$('.ipc',pn);scl=c.scrollHeight>c.clientHeight+2;c.style.touchAction=scl?'pan-y':'none'};
  const r=()=>{const v=I.ip;if(v===lastV)return;lastV=v;pn.style.transform=`translate3d(0,${v<=1?(1-v)*(PH+40):-(v-1)*PH}px,0)`;const h=v<.002;if(h!==pn._h){pn._h=h;pn.style.visibility=h?'hidden':''}onR(Math.min(1,v),PH)};
  const start=y=>{sprStop(I);if(I.ip<.01)fill();b0=I.ip;y0=y;hist=[[y,performance.now()]]};
  const move=y=>{hist.push([y,performance.now()]);if(hist.length>6)hist.shift();let v=b0-(y-y0)/PH;v=v>1?1+(v-1)*.2:Math.max(0,v);I.ip=v;r()};
  const end=()=>{const n=performance.now(),h=hist.filter(x=>n-x[1]<100),vy=h.length>1?(h[h.length-1][0]-h[0][0])/Math.max(16,h[h.length-1][1]-h[0][1]):0;const t=(I.ip-vy*180/PH)>(b0>.5?.7:.3)?1:0;I._v={ip:-vy*1000/PH};sprA(I,{ip:t},{...MS.ds,up:r})};
  const open=()=>{sprStop(I);if(I.ip<.01)fill();sprA(I,{ip:1},{...MS.ds,up:r})},close=()=>sprA(I,{ip:0},{...MS.ds,up:r});
  let pd=null,drag=false;pn.addEventListener('pointerdown',e=>{if(scl&&I.ip>.98&&e.target.closest('.ipc')){pd=null;return}pd={y:e.clientY/K(),id:e.pointerId};drag=false});
  pn.addEventListener('pointermove',e=>{if(!pd||e.pointerId!=pd.id)return;const y=e.clientY/K();if(!drag){if(Math.abs(y-pd.y)<6)return;drag=true;try{pn.setPointerCapture(e.pointerId)}catch(_){}start(pd.y)}move(y)});
  const up=e=>{if(!pd||e.pointerId!=pd.id)return;pd=null;if(drag){drag=false;noClick=true;setTimeout(()=>noClick=false,0);end()}};pn.addEventListener('pointerup',up);pn.addEventListener('pointercancel',up);
  r();return{I,start,move,end,open,close,fill,PH}}

S.video={dk:1,r:({id})=>{const x=P(id);return `<header style="display:flex;align-items:center;padding:20px 12px 12px;gap:8px;position:relative;z-index:3"><button class="ibtn pl" data-a="back" aria-label="Indietro" style="flex:none">${ic('arrow_back')}</button>
<div class="pl" style="border-radius:24px;height:48px;padding:0 18px;display:flex;flex-direction:column;justify-content:center"><b class="emph" style="font-size:16px;line-height:20px;white-space:nowrap">${esc(x.t)}</b><span style="font-size:12px;line-height:16px;color:var(--ink2);white-space:nowrap">${DAY[x.d][0].replace(/^\S+ /,'')} · 4K 60 fps · ${x.mb} MB</span></div><span style="flex:1"></span>
<button class="ibtn pl" data-a="info" aria-label="Dettagli del video">${ic('info')}</button></header>
<div data-media class="vmed" style="position:absolute;left:0;top:200px;width:390px;height:220px;overflow:hidden;background:#0B0908;will-change:transform"><div class="vz" style="position:absolute;inset:0"><div class="ph ph-${x.ph} vv" style="position:absolute;inset:0;will-change:transform"></div></div></div>
<div class="vctl" style="position:absolute;left:0;right:0;top:262px;display:flex;justify-content:center;align-items:center;gap:28px;pointer-events:none">
<button class="btn" data-a="vseek" data-v="-10" aria-label="Indietro di 10 secondi" style="width:56px;height:56px;border-radius:28px;background:rgba(21,17,14,.6);color:#fff">${ic('replay_10')}</button>
<button class="btn vpp" data-a="vplay" style="width:96px;height:96px;border-radius:30px;background:var(--fav);color:var(--onfav);transition:border-radius ${SD.f}ms ${SP.f}"></button>
<button class="btn" data-a="vseek" data-v="10" aria-label="Avanti di 10 secondi" style="width:56px;height:56px;border-radius:28px;background:rgba(21,17,14,.6);color:#fff">${ic('forward_10')}</button></div>
<div style="position:absolute;left:20px;right:20px;bottom:196px;display:flex;flex-direction:column;gap:8px"><div style="display:flex;justify-content:space-between;font-size:13px;font-variant-numeric:tabular-nums"><span class="emph vtc" style="font-weight:700;font-size:15px">0:00</span><span style="color:var(--ink3)">${x.v}</span></div>
<svg class="vbar" width="350" height="20" viewBox="0 0 350 20" style="cursor:pointer;touch-action:none"><path class="w1" fill="none" style="stroke:var(--pri)" stroke-width="5" stroke-linecap="round"/><rect class="w2" y="2" width="5" height="16" rx="2.5" style="fill:var(--pri)"/><path class="w3" style="stroke:var(--s4)" stroke-width="5" stroke-linecap="round"/><circle cx="346" cy="10" r="2.5" style="fill:var(--pri)"/></svg></div>
<div style="position:absolute;left:16px;right:16px;bottom:112px;display:flex;gap:8px">
<button class="btn vsp" data-a="vspeed" style="height:44px;padding:0 16px;border-radius:22px;background:var(--limeC);color:var(--onlC);font-size:14px">1×</button>
${[['vmute','volume_up','Disattiva audio'],['vloop','repeat','Ripeti in loop'],['vpip','picture_in_picture_alt','Picture in picture'],['vrot','screen_rotation','Ruota a schermo intero']].map(a=>`<button class="btn ${a[0]}" data-a="${a[0]}" aria-label="${a[2]}" style="width:44px;height:44px;border-radius:22px;background:var(--s3)">${ic(a[1])}</button>`).join('')}</div>
<div role="toolbar" style="position:absolute;left:16px;right:16px;bottom:28px;height:68px;background:var(--s3);border-radius:34px;display:flex;align-items:center;gap:4px;padding:0 8px">
<button class="ibtn" data-a="vshare" aria-label="Condividi" style="color:var(--lime)">${ic('share')}</button>
<button class="btn" data-a="go" data-v="vedit" style="flex:1;height:52px;border-radius:26px;background:var(--peach);color:var(--onpeach);font-size:16px">${ic('content_cut')}Taglia e modifica</button>
<button class="ibtn" data-a="vframe" aria-label="Salva questo fotogramma come foto">${ic('add_photo_alternate')}</button><button class="ibtn" data-a="vdel" aria-label="Sposta nel cestino" style="color:var(--err)">${ic('delete')}</button></div>`},
 m(el,p,o){el.dataset.pid=p.id;if(o.from&&!RM)ctIn(el,o.from);const x=P(p.id),V={t:0,dur:secs(x.v||'0:30'),on:true,sp:1,amp:6,ph:0,loop:false,mute:false};el._V=V;let last=performance.now();
  const ctr=[...el.children].filter(c=>!c.matches('header,.vmed'));const vm=$('.vmed',el);el._ip=ipanel(el,()=>p.id,(ip,PH)=>{const H=el._H||(el._H=el.clientHeight),A=Math.max(110,H-PH-84-16),s=Math.min(1,A/220),k=1+(s-1)*ip;vm.style.transform=`translate3d(0,${(84+A/2-310)*ip}px,0) scale(${k})`;const rq=Math.round(ip*8)*2;if(rq!==vm._rq){vm._rq=rq;vm.style.borderRadius=(rq/k).toFixed(1)+'px'}const op=Math.max(0,1-ip*2.5).toFixed(3);ctr.forEach(c=>{if(c.classList.contains('ipan'))return;SS(c,'opacity',op);SS(c,'pointerEvents',ip>.3||c.classList.contains('vctl')?'none':'')})});
  zoomable($('.vmed',el),$('.vmed .vz',el),{start:y=>el._ip.start(y),move:y=>el._ip.move(y),end:()=>el._ip.end()});const bar=$('.vbar',el);bar.onpointerdown=e=>{const r=bar.getBoundingClientRect();V.t=Math.max(0,Math.min(1,(e.clientX-r.left)/r.width))*V.dur};
  const w1=$('.w1',el),w2=$('.w2',el),w3=$('.w3',el),tc=$('.vtc',el),vv=$('.vv',el);let lk='',lv='';
  const fr=n=>{if(!el.isConnected)return;requestAnimationFrame(fr);const dt=Math.min(.1,(n-last)/1000);last=n;if(V.on){V.t+=dt*V.sp;if(V.t>=V.dur){if(V.loop)V.t=0;else{V.t=V.dur;V.on=false;vpp(el)}}}
   V.amp+=((V.on&&!RM?6:0)-V.amp)*.12;if(V.amp<.02)V.amp=0;V.ph+=dt*(V.on?8:0);const px=6+V.t/V.dur*334,key=px.toFixed(1)+'|'+(V.amp?V.ph.toFixed(2):0);
   const tr=V.on&&!RM?`scale(${(1.04+Math.sin(V.t/3)*.03).toFixed(4)})`:'';if(tr!==lv){lv=tr;vv.style.transform=tr}
   if(key===lk)return;lk=key;let d='M2 10';for(let i=2;i<=Math.max(2,px-8);i+=3)d+=` L${i} ${(10+Math.sin(i/3.2-V.ph)*V.amp*.6).toFixed(1)}`;
   w1.setAttribute('d',d);w2.setAttribute('x',(px-2.5).toFixed(1));w3.setAttribute('d',`M${Math.min(346,px+9).toFixed(1)} 10 H346`);const ft=fmt(V.t);if(tc.textContent!==ft)tc.textContent=ft};
  vpp(el);requestAnimationFrame(fr)}};
function vpp(el){const V=el._V,b=$('.vpp',el);b.style.borderRadius=V.on?'30px':'48px';b.innerHTML=ic(V.on?'pause':'play_arrow',1,'font-size:44px');b.setAttribute('aria-label',V.on?'Pausa':'Riproduci')}
