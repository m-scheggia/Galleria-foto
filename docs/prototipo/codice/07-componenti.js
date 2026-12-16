/* ---------- componenti ---------- */
const cell=(x,big)=>`<div class="cw${big?' big':''}${sel&&sel.has(x.id)?' on':''}" data-a="open" data-id="${x.id}"><div class="ph ph-${x.ph}" style="${x.fx?'filter:'+x.fx:''}" role="img" aria-label="${esc(x.t)}"></div>${x.v?`<span class="vbadge">${ic('play_arrow',1)}${x.v}</span>`:''}${x.f?`<span class="fv">${ic('favorite',1)}</span>`:''}<span class="ck">${ic('check')}</span></div>`;
const rh=(c,w)=>((w||358)-3*(c-1))/c;
const gridH=(xs,c=4,w)=>`<div class="grid" style="--c:${c};--rh:${rh(c,w)}px">${xs.map(x=>cell(x)).join('')}</div>`;
const HP=(a,icon,lbl,cls='',x='')=>`<button class="ibtn hpill ${cls}" data-a="${a}" aria-label="${lbl}"${x}>${ic(icon)}</button>`;
const bigT=(t,sub,bk)=>`<header class="bh${bk?' bk':''}"><h1 class="ttl wide">${t}</h1></header>${sub?`<p class="tsub">${sub}</p>`:''}`;
const topbar=(t,o={})=>`<div class="tbar${o.bk?' bk':''}"><button class="tpill" data-a="top">${t}${ic('arrow_drop_down')}</button></div>${o.bk?HP('back',o.close?'close':'arrow_back',o.close?'Chiudi':'Indietro','hl'):''}${o.right||''}`;
const sw=(on,a,lbl)=>`<button class="sw${on?' on':''}" role="switch" aria-checked="${on}" aria-label="${lbl}" data-a="${a}"><i></i></button>`;
function burst(host){if(RM)return;const b=document.createElement('span');b.className='burst';b.style.cssText=`position:absolute;z-index:4;left:${host.offsetLeft-14}px;top:${host.offsetTop-14}px;width:${host.offsetWidth+28}px;height:${host.offsetHeight+28}px`;b.innerHTML=Array.from({length:12},(_,i)=>`<i style="transform:rotate(${i*30}deg) translateY(-6px)"></i>`).join('');host.parentElement.append(b);
  $$('i',b).forEach((s,i)=>s.animate([{transform:`rotate(${i*30}deg) translateY(-14px) scaleY(.4)`,opacity:1},{transform:`rotate(${i*30}deg) translateY(-44px) scaleY(1)`,opacity:0}],{duration:520,easing:'cubic-bezier(.2,.8,.3,1)',fill:'forwards'}));
  b.animate([{transform:'rotate(0)'},{transform:'rotate(45deg)'}],{duration:520,easing:SP.e}).onfinish=()=>b.remove();
  host.animate([{transform:'scale(1)'},{transform:'scale(1.25) rotate(-12deg)'},{transform:'scale(1)'}],{duration:SD.f,easing:SP.f})}
function picker(title,items,btn,cb,exclude){const sel2=new Set();const w=sheet(`<h3>${title}</h3><div style="margin:0 -16px">${gridH(items,4,358)}</div><div style="height:12px"></div><button class="fb big1" id="pk" disabled style="opacity:.5">${btn}</button>`);
  w.classList.add('sm');$$('.cw',w).forEach(c=>c.removeAttribute('data-a'));$$('.cw',w).forEach(c=>c.onclick=e=>{e.stopPropagation();const id=c.dataset.id;sel2.has(id)?sel2.delete(id):sel2.add(id);c.classList.toggle('on');fb('tick');const b=$('#pk',w);b.disabled=!sel2.size;b.style.opacity=sel2.size?1:.5;b.textContent=sel2.size?`${btn} (${sel2.size})`:btn});
  $('#pk',w).onclick=()=>{closeTop();cb([...sel2])}}
