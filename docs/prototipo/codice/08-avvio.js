/* ---------- Benvenuto, permessi, indicizzazione ---------- */
S.main={r:()=>`<div style="position:relative;height:352px">
<div class="ph ph-tramonto s-cookie9 wp" style="position:absolute;left:20px;top:40px;width:196px;height:196px;--r:-6deg"></div>
<div class="ph ph-cane s-flower wp" style="position:absolute;left:226px;top:28px;width:138px;height:138px;--r:8deg"></div>
<div class="ph ph-mare wp" style="position:absolute;left:236px;top:178px;width:128px;height:160px;border-radius:64px 64px 20px 20px"></div>
<div class="ph ph-fiori s-sun wp" style="position:absolute;left:150px;top:236px;width:96px;height:96px"></div>
<div class="ph ph-citta wp" style="position:absolute;left:24px;top:256px;width:118px;height:64px;border-radius:32px"></div>
<div class="ph ph-notte s-clover wp" style="position:absolute;left:172px;top:4px;width:60px;height:60px"></div>
<div class="s-cookie12 wp" style="position:absolute;left:168px;top:140px;width:64px;height:64px;background:var(--lime);color:var(--onl);display:flex;align-items:center;justify-content:center">${ic('lock',1,'font-size:30px')}</div></div>
<div style="padding:0 24px;display:flex;flex-direction:column;gap:14px">
<span class="tag" style="align-self:flex-start;font-size:13px">${ic('wifi_off')}Funziona senza Internet</span>
<h1 class="wide" style="margin:0;font-size:46px;line-height:48px;font-weight:850;letter-spacing:-.5px">Le tue foto.<br><span style="color:var(--pri)">Solo qui.</span></h1>
<p style="margin:0;font-size:16px;line-height:23px;color:var(--ink2)">Rullino organizza, cerca e modifica foto e video senza cloud e senza account. Anche il riconoscimento di volti e oggetti avviene sul telefono.</p>
<div style="display:flex;gap:8px;margin-top:4px">${[['cloud_off','Nessun cloud','var(--pri)','20px 6px 6px 20px'],['no_accounts','Nessun account','var(--lime)','6px'],['memory','IA sul telefono','var(--vio)','6px 20px 20px 6px']].map(a=>`<div style="flex:1;background:var(--s2);border-radius:${a[3]};padding:12px 10px;display:flex;flex-direction:column;gap:6px">${ic(a[0],0,'color:'+a[2])}<span style="font-size:13px;line-height:16px;font-weight:600">${a[1]}</span></div>`).join('')}</div></div>
<div style="position:absolute;left:24px;right:24px;bottom:28px;display:flex;flex-direction:column;gap:10px;align-items:center">
<button class="btn" data-a="start" style="width:100%;height:72px;border-radius:36px;background:var(--pri);color:var(--onp);font-size:20px">Inizia${ic('arrow_forward')}</button>
<span style="font-size:13px;color:var(--ink3)">Al passo successivo scegli tu a cosa dare accesso</span></div>`,
 m(el){if(RM)return;$$('.wp',el).forEach((w,i)=>w.animate([{transform:'scale(0) rotate(-30deg)',opacity:0},{transform:`scale(1) rotate(${w.style.getPropertyValue('--r')||'0deg'})`,opacity:1}],{duration:SD.f,delay:120+i*90,easing:SP.f,fill:'backwards'}).onfinish=()=>w.style.transform=`rotate(${w.style.getPropertyValue('--r')||'0deg'})`);
  $$('.wp',el).forEach(w=>w.style.transform=`rotate(${w.style.getPropertyValue('--r')||'0deg'})`)}};
function askPerm(){const w=layer(`<div class="dlg" style="background:#2B2930;color:#E6E0E9;text-align:center"><span class="ms" style="color:#D0BCFF;font-size:28px">photo_library</span><h3 style="font-variation-settings:normal;font-size:20px;font-weight:500;margin:10px 0 18px">Consentire a <b>Rullino</b> di accedere a foto e video su questo dispositivo?</h3>
<div class="grp" style="--s3:#36343B">${[['full','Consenti tutto'],['some','Seleziona foto e video'],['no','Non consentire']].map(a=>`<button class="mi" data-a="perm" data-v="${a[0]}" style="justify-content:center;color:#D0BCFF">${a[1]}</button>`).join('')}</div><p style="margin:14px 0 0;font-size:11px;color:#938F99">Finestra di sistema Android (simulata)</p></div>`,'dlg');w.firstChild.onclick=null}
S.perm={r:()=>`<div style="height:380px;position:relative">
<span class="s-clover" style="position:absolute;left:40px;top:90px;width:90px;height:90px;background:var(--s3)"></span>
<span class="s-cookie9 pp" style="position:absolute;left:120px;top:120px;width:150px;height:150px;background:var(--pc);color:var(--onpc);display:flex;align-items:center;justify-content:center">${ic('hide_image',0,'font-size:64px')}</span>
<span class="s-sun" style="position:absolute;left:270px;top:80px;width:70px;height:70px;background:var(--limeC)"></span></div>
<div style="padding:0 24px"><h1 class="wide" style="margin:0;font-size:34px;line-height:38px;font-weight:850">Non vedo ancora le tue foto</h1><p style="font-size:15px;line-height:22px;color:var(--ink2)">Hai negato l'accesso a foto e video. Puoi darlo per tutto o solo per alcuni elementi: lo cambi quando vuoi.</p></div>
<div style="position:absolute;left:16px;right:16px;bottom:28px;display:flex;flex-direction:column;gap:10px">
<div style="display:flex;gap:12px;align-items:center;padding:12px 14px;border-radius:20px;background:var(--s2);font-size:13px;color:var(--ink2)">${ic('wifi_off',0,'color:var(--lime)')}<span>Rullino non ha il permesso Internet: le tue foto non possono uscire dal telefono.</span></div>
<button class="btn" data-a="perm" data-v="full" style="height:60px;border-radius:30px;background:var(--pri);color:var(--onp);font-size:17px">Consenti accesso completo</button>
<button class="btn" data-a="perm" data-v="some" style="height:56px;border-radius:28px;background:transparent;border:1px solid var(--ol);color:var(--ink);font-size:16px">Scegli solo alcune foto</button></div>`,
 m(el){an($('.pp',el),[{transform:'scale(.6) rotate(-20deg)'},{transform:'none'}],{duration:SD.f,easing:SP.f})}};
S.index={r:()=>`<header class="bh"><h1 class="ttl wide">Foto</h1></header>
<div class="grid" style="margin-top:52px" id="ig">${Array.from({length:16},(_,i)=>`<div style="background:var(--s2);border-radius:4px;opacity:${i<8?1:i<12?.6:.3}"></div>`).join('')}</div>
<section role="status" style="position:absolute;left:16px;right:16px;bottom:28px;background:var(--s3);border-radius:36px;padding:28px 24px 24px;display:flex;flex-direction:column;align-items:center;text-align:center;gap:10px">
<div style="width:88px;height:88px;border-radius:44px;background:var(--s4);display:flex;align-items:center;justify-content:center">${ld(60)}</div>
<h2 class="emph" style="margin:6px 0 0;font-size:24px;line-height:30px;font-weight:800">Sto mettendo in ordine<br><span id="icnt">0</span> ricordi</h2>
<p style="margin:0;font-size:14px;line-height:20px;color:var(--ink2)">Leggo date, luoghi e volti direttamente sul telefono. Puoi già sfogliare mentre lavoro.</p>
<button class="btn" data-a="tab" data-v="foto" style="margin-top:8px;height:48px;padding:0 22px;border-radius:24px;background:transparent;border:1px solid var(--ol);font-size:15px">Sfoglia intanto</button></section>`,
 m(el,p){const run=()=>{const cells=$$('#ig>div',el),ph=vis().slice(0,16);let i=0;const tk=setInterval(()=>{if(!el.isConnected)return clearInterval(tk);if(i<16){const c=cells[i];c.className='ph ph-'+ph[i].ph;c.style.opacity=1;an(c,[{transform:'scale(.6)',opacity:0},{transform:'none',opacity:1}],{duration:SD.f,easing:SP.f})}
   $('#icnt',el).textContent=Math.min(9302,Math.round(9302*(i+1)/22)).toLocaleString('it-IT');if(++i>22){clearInterval(tk);go('foto',{},{root:1,t:'fade'})}},150)};
  p.ask?setTimeout(askPerm,350):run();el._run=run}};
