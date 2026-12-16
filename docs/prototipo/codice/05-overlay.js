/* ---------- overlay: sheet, dialog, snackbar ---------- */
const L=[];
function layer(html,kind){const w=document.createElement('div');w.className='lay';w.innerHTML=`<div class="scrim"></div>${html}`;OV.append(w);
  const box=w.lastElementChild;an(w.firstChild,[{opacity:0},{opacity:1}],{duration:200,easing:'linear'});
  an(box,kind=='sheet'?[{transform:'translateY(100%)'},{transform:'none'}]:kind=='full'?[{opacity:0,transform:'scale(1.04)'},{opacity:1,transform:'none'}]:[{opacity:0,transform:'translateY(-50%) scale(.85)'},{opacity:1,transform:'translateY(-50%)'}],{duration:RM?120:kind=='sheet'?420:320});
  const l={w,kind,c(){const sc=w.firstChild,s0=nowS(sc),b0=nowS(box);freeze(sc);freeze(box);an(sc,[{opacity:s0.opacity},{opacity:0}],{duration:200,fill:'forwards',easing:'linear'});
    an(box,kind=='sheet'?[{transform:b0.transform},{transform:'translateY(100%)'}]:[{opacity:b0.opacity,transform:b0.transform},{opacity:0,transform:b0.transform}],{duration:220,easing:'cubic-bezier(.3,0,.8,.15)',fill:'forwards'}).onfinish=()=>w.remove();l.onc&&l.onc()}};
  L.push(l);w.firstChild.onclick=()=>closeTop();
  if(kind=='sheet'){const g=$('.grab',box);let y0=null,t0=0;g&&(g.style.touchAction='none',g.onpointerdown=e=>{const c=new DOMMatrix(getComputedStyle(box).transform).m42;freeze(box);t0=c;box.style.transform=`translateY(${c}px)`;y0=e.clientY;g.setPointerCapture(e.pointerId)},g.onpointermove=e=>{if(y0!=null)box.style.transform=`translateY(${Math.max(0,t0+(e.clientY-y0)/K())}px)`},g.onpointerup=e=>{if(y0==null)return;const dy=t0+(e.clientY-y0)/K();y0=null;if(dy>80)closeTop();else{const fr=box.style.transform;box.style.transform='';an(box,[{transform:fr},{transform:'none'}],{duration:SD.s,easing:SP.s})}})}
  return w}
const closeTop=()=>{const l=L.pop();if(!l)return false;l.c();return true};
const sheet=(html,cls='')=>layer(`<div class="sheet ${cls}"><span class="grab"></span>${html}</div>`,'sheet');
function dlg(t,b,acts){const w=layer(`<div class="dlg" role="dialog"><h3>${t}</h3>${b?`<div>${b}</div>`:''}<div class="da">${acts.map((a,i)=>`<button class="${a[2]||'tb'}" data-k="${i}">${a[0]}</button>`).join('')}</div></div>`,'dlg');
  $$('[data-k]',w).forEach(x=>x.onclick=()=>{const a=acts[x.dataset.k];closeTop();a[1]&&a[1](w)});return w}
let snkT;function snack(msg,act,fn,ms){$$('.snk').forEach(x=>x.remove());const s=document.createElement('div');s.className='snk';s.innerHTML=`<span>${msg}</span>${act?`<button>${act}</button>`:''}`;
  if(act)s.lastChild.onclick=()=>{fn&&fn();hide()};OV.append(s);an(s,[{transform:'translateY(30px)',opacity:0},{transform:'none',opacity:1}]);
  const hide=()=>an(s,[{opacity:1},{opacity:0,transform:'translateY(20px)'}],{duration:200,fill:'forwards'}).onfinish=()=>s.remove();clearTimeout(snkT);snkT=setTimeout(hide,ms||3800)}
const toast=m=>snack(m);
function share(n){sheet(`<h3>Condividi ${n>1?n+' elementi':'1 elemento'}</h3><p style="margin:0 4px 14px;color:var(--ink3);font-size:13px">Rullino non usa Internet: passa i file alle app installate sul telefono.</p>
<div style="display:grid;grid-template-columns:repeat(4,1fr);gap:10px;text-align:center;font-size:12px">${[['sms','Messaggi'],['bluetooth','Bluetooth'],['nearby','Quick Share'],['folder','Salva su file'],['mail','Email'],['print','Stampa'],['content_copy','Copia'],['qr_code','Codice QR']].map(a=>`<button data-a="shared" style="border:0;background:none;display:flex;flex-direction:column;align-items:center;gap:6px;font:500 12px 'Roboto Flex'"><span style="width:56px;height:56px;border-radius:20px;background:var(--s3);display:flex;align-items:center;justify-content:center;color:var(--lime)">${ic(a[0])}</span>${a[1]}</button>`).join('')}</div>`)}
const loaders=()=>{if(RM)return;const S=['s-cookie9','s-flower','s-sun','s-puffy','s-clover','s-cookie12','s-rsq'];$$('.ld').forEach(e=>{const i=(+e.dataset.i||0)+1;e.dataset.i=i;e.style.clipPath=`var(--${S[i%7]})`})};setInterval(loaders,700);
const ld=(sz,c)=>`<span class="ld" style="width:${sz}px;height:${sz}px;clip-path:var(--s-cookie9)${c?';background:'+c:''}"></span>`;
