/* ---------- router ---------- */
const S={};let stack=[];
const REV={fwd:'back',up:'down',zoom:'unzoom',fade:'fade',reveal:'back',none:'back'},TABS=['foto','album','mem'];
function go(id,p={},o={}){const cur=stack[stack.length-1],ce=view.lastElementChild,csc=ce&&$('.sc',ce);if(cur&&csc)cur.sy=csc.scrollTop;if(o.root)stack=[];else if(o.replace)stack.pop();stack.push({id,p,t:o.t||'fwd'});show(o.t||'fwd',o)}
function back(t){if(closeTop())return;{const pg=view.lastElementChild;if(pg&&pg._ip&&pg._ip.I.ip>.05){pg._ip.close();return}}if(stack.length<2){if(stack[0]&&stack[0].id!='foto'&&st.onb)go('foto',{},{root:1,t:'fade'});return}const c=stack.pop();show(t||REV[c.t]||'back')}
const refresh=()=>show('none',{refresh:1});
function mk(e,o={}){const d=S[e.id],el=document.createElement('div');el.className='pg'+(d.dk?' dk':'')+(d.cls?' '+d.cls:'');el.dataset.id=e.id;el.innerHTML=d.r(e.p,o);return el}
function show(t,o={}){const {id,p}=stack[stack.length-1],d=S[id];const old=view.lastElementChild;
  if(old&&old.dataset.id&&S[old.dataset.id].x&&(t!='none'||old.dataset.id!=id))S[old.dataset.id].x(old);
  $$('.snk').forEach(x=>x.remove());
  [...view.children].forEach(c=>{if(c!==old&&!c.getAnimations().length)c.remove()});
  const sv=o.refresh&&old?$$('.sc,.arow,.mcar,.chips,.tl',old).map(x=>[x.scrollTop,x.scrollLeft]):null;
  const el=mk(stack[stack.length-1],o);view.append(el);
  common(el);d.m&&d.m(el,p,o);const sy=stack[stack.length-1].sy,esc2=$('.sc',el);if(sy&&esc2&&!o.refresh){esc2.scrollTop=sy;esc2.dispatchEvent(new Event('scroll'))}if(sv)$$('.sc,.arow,.mcar,.chips,.tl',el).forEach((x,i)=>{if(sv[i]){x.scrollTop=sv[i][0];x.scrollLeft=sv[i][1];x.dispatchEvent(new Event('scroll'))}});
  if(!o.refresh)syncNav(id,t=='unzoom'||t=='zoom');const of=old&&old.querySelector('.fsb');of&&!o.refresh&&of.animate([{transform:'none',opacity:1},{transform:'scale(.4)',opacity:0}],{duration:120,easing:'cubic-bezier(.3,0,.8,.15)',fill:'forwards'});trans(old,el,t,o);const nf=$('.fsb',el);if(nf&&!o.refresh&&!RM)nf.animate([{transform:'scale(0) rotate(-90deg)',borderRadius:'28px',opacity:0},{transform:'none',borderRadius:'20px',opacity:1}],{duration:SD.f,delay:t=='none'?0:420,easing:SP.f,fill:'backwards'});st.nav=stack;save();$('#jump').value=id}
const SPV=[];{const w=Math.sqrt(800),z=.6,wd=w*Math.sqrt(1-z*z),T=SD.f/1000;for(let n=0;n<=60;n++){const t=n/60*T;SPV.push(n==60?1:1-Math.exp(-z*w*t)*(Math.cos(wd*t)+z*w/wd*Math.sin(wd*t)))}}
function indSet(g,l,w,a0){const [c1,m,c2]=g.querySelectorAll('.pind i');if(a0){const L0=txOf(c1);a0=[L0,txOf(c2)+26-L0]}[c1,m,c2].forEach(x=>x.getAnimations().forEach(q=>q.cancel()));const T=(L,W)=>[`translateX(${L}px)`,`translateX(${L+25}px) scaleX(${Math.max(1,W-50)})`,`translateX(${L+W-26}px)`];
  const f=T(l,w);[c1,m,c2].forEach((x,q)=>x.style.transform=f[q]);
  if(a0){const fr=SPV.map(v=>T(a0[0]+(l-a0[0])*v,a0[1]+(w-a0[1])*v));[c1,m,c2].forEach((x,q)=>x.animate(fr.map(t=>({transform:t[q]})),{duration:SD.f,easing:'linear'}))}g._ind=[l,w]}
function syncNav(id,now){const g=$('#gnav');if(!g.innerHTML)g.innerHTML=`<div class="fscrim"></div><div class="bn"><nav class="pn" aria-label="Navigazione principale"><span class="pind"><i style="border-radius:26px 0 0 26px"></i><i style="width:1px;transform-origin:0 0"></i><i style="border-radius:0 26px 26px 0"></i></span>${[['foto','photo','Foto'],['album','photo_album','Album'],['mem','auto_awesome','Ricordi']].map(([k,i,l])=>`<a data-a="tab" data-v="${k}" aria-label="${l}">${ic(i)}<span class="lb">${l}</span></a>`).join('')}</nav><button class="sfab" data-a="search" aria-label="Cerca nelle tue foto">${ic('search')}</button></div>`;
  g.classList.toggle('now',!!now);const on=TABS.includes(id)&&!sel;g.classList.toggle('hid',!on);
  if(TABS.includes(id)){const as=$$('.pn a',g),prev=as.findIndex(a=>a.classList.contains('on')),x0=as.map(a=>a.offsetLeft+txOf(a));as.forEach(a=>a.getAnimations().forEach(q=>q.cancel()));g.classList.add('meas');
   as.forEach(a=>{const on2=a.dataset.v==id;a.classList.toggle('on',on2);$('.ms',a).classList.toggle('f',on2);on2?a.setAttribute('aria-current','page'):a.removeAttribute('aria-current')});
   const x1=as.map(a=>a.offsetLeft),ni=as.findIndex(a=>a.dataset.v==id),L1=as[ni].offsetLeft,W1=as[ni].offsetWidth;g.classList.remove('meas');
   const go2=prev>=0&&prev!=ni&&!RM&&!now&&!g.classList.contains('hid')&&g._ind;indSet(g,L1,W1,go2?g._ind:null);
   if(go2){as.forEach((a,q)=>{const d=x0[q]-x1[q];if(Math.abs(d)>1)a.animate(SPV.map(v=>({transform:`translateX(${d*(1-v)}px)`})),{duration:SD.f,easing:'linear'})});
    $('.ms',as[ni]).animate([{transform:'scale(1) rotate(0)'},{transform:'scale(.7) rotate(-14deg)',offset:.25},{transform:'scale(1.18) rotate(6deg)',offset:.6},{transform:'scale(1) rotate(0)'}],{duration:520,easing:'ease-out'})}}
  if(now)requestAnimationFrame(()=>requestAnimationFrame(()=>g.classList.remove('now')))}
const EM='cubic-bezier(.2,0,0,1)',col=v=>getComputedStyle(scr).getPropertyValue(v).trim();
function bgFade(el,inn,d){const c=getComputedStyle(el).backgroundColor,b=document.createElement('div');b.style.cssText=`position:absolute;inset:0;pointer-events:none;background:${c};will-change:opacity`;el.style.backgroundColor='transparent';el.prepend(b);const a=b.animate([{opacity:inn?0:1},{opacity:inn?1:0}],{duration:d,easing:'linear',fill:'forwards'});if(inn)a.onfinish=()=>{el.style.backgroundColor='';b.remove()}}
function ghost(r,bg,rad,icon){const g=document.createElement('div');g.style.cssText=`position:absolute;z-index:80;contain:strict;left:${r.x}px;top:${r.y}px;width:${r.w}px;height:${r.h}px;border-radius:${rad}px;background:${bg};box-shadow:0 8px 24px rgba(0,0,0,.4);overflow:hidden`;if(icon)g.innerHTML=`<span class="ms" style="position:absolute;top:50%;left:0;transform:translate(22px,-50%);font-size:28px">search</span>`;OV.append(g);return g}
const ICO=[{transform:'translate(22px,-50%)',fontSize:'28px',color:'#1E2600'},{transform:'translate(20px,-50%)',fontSize:'24px',color:'#FF8A4C'}];
const box=(r,rad,bg)=>({left:r.x+'px',top:r.y+'px',width:r.w+'px',height:r.h+'px',borderRadius:rad+'px',backgroundColor:bg});
const insetOf=r=>{const W=scr.offsetWidth,H=scr.offsetHeight;return `inset(${r.y}px ${W-r.x-r.w}px ${H-r.y-r.h}px ${r.x}px round 6px)`};
function ctIn(b,r){b.animate([{clipPath:insetOf(r)},{clipPath:'inset(0px 0px 0px 0px round 0px)'}],{duration:340,easing:EM});
  [...b.children].filter(x=>!x.hasAttribute('data-media')).forEach(x=>x.animate([{opacity:0},{opacity:1}],{duration:180,delay:150,easing:'linear',fill:'backwards'}))}
function trans(a,b,t,o={}){if(!a)return;const done=()=>a.remove();if(t=='none'){a.getAnimations().forEach(x=>x.cancel());return done()}a.style.pointerEvents='none';const A0=nowS(a);freeze(a);
  if(RM){b.animate([{opacity:0},{opacity:1}],{duration:150});a.animate([{opacity:A0.opacity},{opacity:0}],{duration:150,fill:'forwards'}).onfinish=done;return}
  const ax=(d,s)=>{const T=v=>`translate${d}(${v}px)`;if(s<0)view.insertBefore(b,a);
    a.animate([{opacity:A0.opacity,transform:A0.transform},{opacity:0,transform:T(-9*s),offset:.3},{opacity:0,transform:T(-30*s)}],{duration:400,easing:EM,fill:'forwards'}).onfinish=done;
    b.animate([{opacity:0,transform:T(30*s)},{opacity:0,transform:T(21*s),offset:.3},{opacity:1,transform:'none'}],{duration:400,easing:EM})};
  if(t=='fwd')return ax('X',1);if(t=='back')return ax('X',-1);if(t=='up')return ax('Y',1);if(t=='down')return ax('Y',-1);
  if(t=='zoom'||t=='reveal'){a.animate([{transform:A0.transform,opacity:A0.opacity,filter:'brightness(1)'},{transform:'scale(.94)',opacity:A0.opacity,filter:'brightness(.45)'}],{duration:450,easing:EM,fill:'forwards'}).onfinish=done;return}
  if(t=='unzoom'){view.insertBefore(b,a);const id=a.dataset.id;let cell=null,cr,fab;
    if(id=='viewer'||id=='video'){cell=$(`.cw[data-id="${a.dataset.pid}"]`,b);if(cell){cr=rel(cell);const sr=rel(b.querySelector('.sc')||b);if(cr.y+cr.h<sr.y||cr.y>sr.y+sr.h)cell=null}}
    b.animate([{transform:'scale(.94)',filter:'brightness(.45)'},{transform:'none',filter:'brightness(1)'}],{duration:450,easing:EM});
    if(cell){[...a.children].filter(x=>!x.hasAttribute('data-media')).forEach(x=>x.animate([{opacity:1},{opacity:0}],{duration:100,fill:'forwards'}));
      a.animate([{clipPath:'inset(0px 0px 0px 0px round 0px)'},{clipPath:insetOf(cr)}],{duration:300,easing:EM,fill:'forwards'}).onfinish=done;return}
    const bar=$('.sbar',a);if(id=='search'&&bar&&TABS.includes(b.dataset.id)){const W=scr.offsetWidth,H=scr.offsetHeight,f={x:W-84,y:H-86,w:68,h:68};let g=a._g,r,bgc;
      if(g&&g.isConnected){freeze(g);freeze($('.ms',g));const cs=getComputedStyle(g);r={x:parseFloat(cs.left),y:parseFloat(cs.top),w:parseFloat(cs.width),h:parseFloat(cs.height)};bgc=cs.backgroundColor;g.remove()}else{r=rel(bar);bgc=col('--s4')}
      g=ghost(r,bgc,30);
      bar.style.opacity=0;$$('header,.sc,.srec',a).forEach(x=>x.animate([{opacity:1},{opacity:0,transform:'translateY(16px)'}],{duration:160,fill:'forwards'}));bgFade(a,0,260);
      const fb2=$('#gnav .sfab');fb2&&(fb2.style.opacity=0);g.innerHTML=`<span class="ms" style="position:absolute;top:50%;left:0;font-size:24px">search</span>`;
      $('.ms',g).animate([{...ICO[1],color:col('--pri')},{...ICO[0],color:col('--onl')}],{duration:260,easing:EM,fill:'forwards'});
      g.animate([box(r,30,bgc),box(f,26,col('--lime'))],{duration:260,easing:EM,fill:'forwards'}).onfinish=()=>{g.remove();fb2&&(fb2.style.opacity='');done()};return}
    a.animate([{opacity:A0.opacity,transform:A0.transform},{opacity:0,transform:'scale(.96)'}],{duration:260,easing:EM,fill:'forwards'}).onfinish=done;return}
  a.animate([{opacity:A0.opacity,transform:A0.transform},{opacity:0,transform:A0.transform}],{duration:110,easing:'cubic-bezier(.4,0,1,1)',fill:'forwards'}).onfinish=done;
  b.animate([{opacity:0,transform:'scale(.92)'},{opacity:1,transform:'none'}],{duration:320,delay:90,easing:EM,fill:'backwards'})}
function common(el){const sc=$('.sc',el);if(!sc||!$('.tbar',el))return;let r=0;sc.addEventListener('scroll',()=>{r||(r=requestAnimationFrame(()=>{r=0;el.classList.toggle('col',sc.scrollTop>56)}))},{passive:true})}
const K=()=>scr.getBoundingClientRect().width/scr.offsetWidth||1;
const rel=el=>{const a=el.getBoundingClientRect(),b=scr.getBoundingClientRect(),k=b.width/scr.offsetWidth;return{x:(a.left-b.left)/k,y:(a.top-b.top)/k,w:a.width/k,h:a.height/k}};
function grow(el,color,r0,cb){const r=rel(el),d=document.createElement('div');d.style.cssText=`position:absolute;z-index:80;contain:strict;background:${color};left:${r.x}px;top:${r.y}px;width:${r.w}px;height:${r.h}px;border-radius:${r0}px`;OV.append(d);
  const W=scr.offsetWidth,H=scr.offsetHeight;
  an(d,[{left:r.x+'px',top:r.y+'px',width:r.w+'px',height:r.h+'px',borderRadius:r0+'px'},{left:r.x+'px',top:r.y+'px',width:r.w+'px',height:r.h+'px',borderRadius:Math.min(r0,20)+'px',offset:.2},{left:0,top:0,width:W+'px',height:H+'px',borderRadius:'0px'}],{duration:RM?60:460,easing:SP.e,fill:'forwards'}).onfinish=()=>{cb();an(d,[{opacity:1},{opacity:0}],{duration:260,fill:'forwards',easing:'linear'}).onfinish=()=>d.remove()}}
