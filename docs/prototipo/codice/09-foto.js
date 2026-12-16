/* ---------- Foto ---------- */
let sel=null;const FL=['Tutto','Video','Preferiti','Screenshot','Selfie'],LV=[3,4,5,8];
const fltF={Tutto:()=>1,Video:x=>x.v,Preferiti:x=>x.f,Screenshot:x=>x.s,Selfie:x=>x.e};
S.foto={r:()=>`<div class="sc"><header class="bh"><h1 class="ttl wide">Foto</h1><span class="tag">${ic('smartphone')}9.302 locali</span></header>
<div class="chips">${FL.map(f=>`<button class="chip${st.flt==f?' on':''}" data-a="flt" data-v="${f}">${st.flt==f?ic('done',0,'font-size:18px'):''}${f}</button>`).join('')}</div><div id="fg" style="touch-action:pan-y"></div></div>
<div class="tbar"><button class="tpill" data-a="months"><span id="mo">Dicembre 2026</span>${ic('arrow_drop_down')}</button></div><button class="ibtn hpill" data-a="fmenu" aria-label="Altre opzioni">${ic('more_vert')}</button><div id="fhd"></div><div id="fbot"></div>`,
 m(el){sel=null;st.onb=true;fgrid(el);fbot(el);const sc=$('.sc',el);let mo='';
  let mr=0;const mchk=()=>{mr=0;const y=sc.scrollTop;if(!el._hs)el._hs=$$('.shd',el).map(h=>[h.offsetTop,h.dataset.m]);let m='Dicembre 2026';for(const h of el._hs){if(h[0]-y<90)m=h[1];else break}if(m!=mo){if(mo){const s=$('#mo',el);s.textContent=m;an(s,[{transform:'translateY(60%)',opacity:0},{transform:'none',opacity:1}],{duration:320});fb('month')}mo=m}};sc.addEventListener('scroll',()=>{mr||(mr=requestAnimationFrame(mchk))},{passive:true});
  const fg=$('#fg',el),pt=new Map();let lp,p0,d0=0,drag=false;const dist=()=>{const v=[...pt.values()];return Math.hypot(v[0][0]-v[1][0],v[0][1]-v[1][1])};
  fg.addEventListener('pointerdown',e=>{pt.set(e.pointerId,[e.clientX,e.clientY]);if(pt.size==2){clearTimeout(lp);d0=dist();return}p0=[e.clientX,e.clientY];const c=e.target.closest('.cw');if(!c)return;
   lp=setTimeout(()=>{lp=null;noClick=true;if(!sel){sel=new Set([c.dataset.id]);fb('long');setSel(el)}else{togSel(el,c.dataset.id)}drag=true;sc.style.overflow='hidden'},450)});
  fg.addEventListener('pointermove',e=>{if(pt.has(e.pointerId))pt.set(e.pointerId,[e.clientX,e.clientY]);if(pt.size==2&&d0){const r=dist()/d0;if(r>1.3){cols(el,-1);d0=dist()}else if(r<.77){cols(el,1);d0=dist()}return}
   if(lp&&Math.hypot(e.clientX-p0[0],e.clientY-p0[1])>8){clearTimeout(lp);lp=null}
   if(drag){const t=document.elementFromPoint(e.clientX,e.clientY);const c=t&&t.closest('.cw');if(c&&!sel.has(c.dataset.id)){sel.add(c.dataset.id);c.classList.add('on');fb('tick');selHeadR(el)}}});
  const up=e=>{pt.delete(e.pointerId);clearTimeout(lp);lp=null;if(drag){drag=false;sc.style.overflow=''}if(pt.size<2)d0=0};
  fg.addEventListener('pointerup',up);fg.addEventListener('pointercancel',up);
  fg.addEventListener('wheel',e=>{if(!e.ctrlKey)return;e.preventDefault();cols(el,e.deltaY<0?-1:1)},{passive:false})},
 x(){sel=null}};
let shR=0;const selHeadR=el=>{shR||(shR=requestAnimationFrame(()=>{shR=0;sel&&selHead(el)}))};
function fgrid(el){el._hs=null;const c=st.cols,w=$('.sc',el).clientWidth-32||358,xs=vis().filter(fltF[st.flt]);
  const g=DORD.map(d=>[d,xs.filter(x=>x.d==d)]).filter(a=>a[1].length);
  $('#fg',el).innerHTML=g.length?g.map(([d,ys],gi)=>{const pl=[...new Set(ys.map(x=>x.pl).filter(Boolean))][0];
   return `<div class="shd" data-m="${DAY[d][2]}" data-d="${d}"><h2 class="emph">${DAY[d][0]}</h2><span class="sx">${sel?'':(gi==0&&d=='d15'?DAY[d][1]:pl?ic('location_on')+pl:ys.length+' elementi')}</span></div>
   <div class="grid" style="--c:${c};--rh:${rh(c,w)}px">${ys.map((x,i)=>cell(x,x.b&&c>=4&&i==0)).join('')}</div>`}).join(''):`<div class="emp">${ic('filter_alt_off')}<b style="font-size:18px;color:var(--ink)">Niente da mostrare</b>Nessun elemento con il filtro «${st.flt}».</div>`;
  if(sel)selHead(el)}
function cols(el,dir){const i=LV.indexOf(st.cols),n=Math.max(0,Math.min(3,(i<0?1:i)+dir));if(LV[n]==st.cols)return;
  const f={};$$('.cw',el).forEach(c=>f[c.dataset.id]=c.getBoundingClientRect());st.cols=LV[n];save();fgrid(el);fb('pinch');
  if(RM)return;$$('.cw',el).forEach(c=>{const a=f[c.dataset.id];if(!a)return;const b=c.getBoundingClientRect();if(!b.width)return;c.style.transformOrigin='0 0';
   c.animate([{transform:`translate(${(a.left-b.left)/K()}px,${(a.top-b.top)/K()}px) scale(${a.width/b.width},${a.height/b.height})`},{transform:'none'}],{duration:SD.s,easing:SP.s})});
  snack(`Griglia: ${LV[n]} colonne`,null,null,1400)}
function setSel(el){if(sel){el.classList.add('sm');fbot(el);syncNav('foto');$$('.cw',el).forEach(c=>c.classList.toggle('on',sel.has(c.dataset.id)));selHead(el);return}
  const h=$('#fhd',el),b=$('#fbot',el),out=[{opacity:1,transform:'none'},{opacity:0,transform:'translateY(24px)'}];
  if(RM){h.innerHTML='';b.innerHTML='';el.classList.remove('sm');syncNav('foto');return fgrid(el)}
  [...h.children].forEach(x=>x.animate([{opacity:1},{opacity:0}],{duration:180,fill:'forwards'}));[...b.children].forEach(x=>x.animate(out,{duration:220,easing:'cubic-bezier(.3,0,.8,.15)',fill:'forwards'}));
  $$('.cw.on',el).forEach(c=>c.classList.remove('on'));$$('.ck',el).forEach(c=>c.animate([{opacity:1,transform:'scale(1)'},{opacity:0,transform:'scale(.4)'}],{duration:200,fill:'forwards'}));
  setTimeout(()=>{syncNav('foto')},120);
  setTimeout(()=>{if(sel)return;h.innerHTML='';b.innerHTML='';el.classList.remove('sm');fgrid(el);an($('.hpill',el),[{opacity:0,transform:'scale(.6)'},{opacity:1,transform:'none'}],{duration:SD.f,easing:SP.f})},380)}
function togSel(el,id){sel.has(id)?sel.delete(id):sel.add(id);const c=$(`.cw[data-id="${id}"]`,el);c&&c.classList.toggle('on');fb('tick');if(!sel.size){sel=null;setSel(el)}else selHead(el)}
function selHead(el){const h=$('#fhd',el);if(!sel)return;const fresh=!h.innerHTML;h.innerHTML=`<div class="tbar bk" style="opacity:1;z-index:7;pointer-events:none"><span class="tpill" style="padding:0 18px">${sel.size} selezionat${sel.size==1?'o':'i'}</span></div>${HP('selx','close','Annulla selezione','hl',' style="z-index:8"')}`;
  if(fresh)[...h.children].forEach(x=>an(x,[{opacity:0},{opacity:1}],{duration:200,easing:'linear'}));
  $$('.shd',el).forEach(s=>{const ids=$$(`.cw`,s.nextElementSibling).map(c=>c.dataset.id),n=ids.filter(i=>sel.has(i)).length;$('.sx',s).innerHTML=n?`<span style="color:var(--lime);display:inline-flex;gap:4px;align-items:center">${ic('check_circle',1,'font-size:18px')}${n} di ${ids.length}</span>`:''});
  const hint=$('#shint',el);hint&&(hint.lastChild.textContent=`Trascina per selezionarne altre · ${mbs([...sel].map(P))} in totale`)}
function fbot(el){const b=$('#fbot',el);
  b.innerHTML=sel?`<div id="shint" style="position:absolute;left:16px;right:16px;bottom:104px;background:var(--s3);border-radius:16px;padding:12px 14px;display:flex;align-items:center;gap:10px;font-size:13px;color:var(--ink2);z-index:6">${ic('swipe',0,'color:var(--vio)')}<span></span></div>
<div class="bn" style="bottom:28px"><div role="toolbar" aria-label="Azioni sugli elementi selezionati" style="flex:1;height:64px;background:var(--s4);border-radius:32px;display:flex;align-items:center;justify-content:space-around;padding:0 6px">
<button class="ibtn" data-a="sfav" aria-label="Aggiungi ai preferiti" style="color:var(--fav)">${ic('favorite')}</button><button class="ibtn" data-a="salb" aria-label="Aggiungi a un album" style="color:var(--alb)">${ic('library_add')}</button>
<button class="ibtn" data-a="spriv" aria-label="Sposta nella cartella privata" style="color:var(--vio)">${ic('lock')}</button><button class="ibtn" data-a="strash" aria-label="Sposta nel cestino" style="color:var(--err)">${ic('delete')}</button><button class="ibtn" data-a="smore" aria-label="Altre azioni">${ic('more_vert')}</button></div>
<button class="btn" data-a="sshare" aria-label="Condividi" style="width:64px;height:64px;border-radius:22px;background:var(--lime);color:var(--onl)">${ic('share',1,'font-size:28px')}</button></div>`
  :'';
  b.lastElementChild&&an(b.lastElementChild,[{transform:'translateY(40px) scale(.9)',opacity:0},{transform:'none',opacity:1}],{duration:SD.f,easing:SP.f});if(sel)selHead(el)}
