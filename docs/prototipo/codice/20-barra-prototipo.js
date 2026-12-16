/* ---------- banner ---------- */
const J=[['main','Benvenuto'],['perm','Accesso negato'],['index','Prima indicizzazione'],['foto','Foto'],['viewer','Visualizzatore'],['info','Dettagli foto'],['video','Lettore video'],['edit','Editor foto'],['vedit','Editor video'],['album','Album'],['adet','Album vuoto'],['search','Ricerca'],['map','Luoghi'],['mem','Ricordi'],['clean','Pulizia'],['lock','Cartella privata'],['priv','Privata (contenuto)'],['trash','Cestino'],['set','Impostazioni']];
$('#jump').innerHTML=J.map(j=>`<option value="${j[0]}">${j[1]}</option>`).join('');
$('#jump').onchange=e=>{const v=e.target.value,f=vis().find(x=>!x.v),vd=vis().find(x=>x.v);while(L.length)closeTop();
  const p={viewer:{id:f.id,list:vis().filter(x=>!x.v).map(x=>x.id)},info:{id:f.id},video:{id:vd?vd.id:'p3'},edit:{id:f.id}}[v]||{};
  if(v=='adet'){let i=st.al.findIndex(a=>!a.ids.length);if(i<0){st.al.push({n:'Weekend a Torino',ph:'lago',sh:'s-puffy',ids:[]});i=st.al.length-1;save()}p.a=i}
  if(v=='priv'){go('lock',{},{root:1,t:'fade'});return go('priv',{},{t:'reveal'})}
  ['foto','album','mem','main','perm','index'].includes(v)?go(v,{},{root:1,t:'fade'}):(go('foto',{},{root:1,t:'none'}),go(v,p,{t:'fwd'}))};
$('#hot').onchange=e=>scr.classList.toggle('hot',e.target.checked);$('#snd').onclick=sounds;
$('#rst').onclick=()=>{try{localStorage.removeItem(KEY)}catch(e){}st=init();while(L.length)closeTop();theme();go('main',{},{root:1,t:'fade'})};
/* tastiera: altezza del telefono bloccata, la barra sale con la tastiera invece di rifare tutto il layout */
const DEV=$('#dev'),VV=window.visualViewport,MOB=matchMedia('(max-width:520px)');let lockW=0,lockH=0,kbCur=-1,shrT,VKH=0;
const typing=()=>{const a=document.activeElement;return !!a&&(a.tagName=='TEXTAREA'||(a.tagName=='INPUT'&&!/checkbox|radio|range|button/.test(a.type)))};
function setKb(v){v=v<80?0:Math.round(v);if(v==kbCur)return;kbCur=v;scr.style.setProperty('--kb',v+'px')}
function kbUpd(){if(!MOB.matches||!typing())return setKb(0);const r=DEV.getBoundingClientRect(),vb=VV?Math.min(innerHeight,VV.offsetTop+VV.height):innerHeight;let ov=r.bottom-vb;if(VKH)ov=Math.max(ov,r.bottom-(innerHeight-VKH));setKb(ov)}
const fit=()=>{const b=$('#bar').offsetHeight;document.documentElement.style.setProperty('--bh',b+'px');DEV.style.setProperty('--k',Math.min(1,(innerHeight-b-34)/844));
  if(MOB.matches){const H=innerHeight-b;clearTimeout(shrT);if(innerWidth!=lockW||H>lockH||!lockH){lockW=innerWidth;lockH=H}else if(H<lockH&&!typing())shrT=setTimeout(()=>{if(!typing()){lockH=innerHeight-$('#bar').offsetHeight;DEV.style.height=lockH+'px'}},500);DEV.style.height=lockH+'px'}else{lockH=0;DEV.style.height=''}
  kbUpd()};
addEventListener('resize',fit);VV&&(VV.addEventListener('resize',kbUpd),VV.addEventListener('scroll',kbUpd));fit();
try{const vk=navigator.virtualKeyboard;if(vk&&MOB.matches&&window.top===window){vk.overlaysContent=true;vk.addEventListener('geometrychange',e=>{VKH=e.target.boundingRect.height;kbUpd()})}}catch(e){}
document.addEventListener('focusin',()=>setTimeout(kbUpd,60));document.addEventListener('focusout',()=>setTimeout(kbUpd,0));
document.addEventListener('scroll',e=>{const t=e.target;if(t===document){if(scrollY||scrollX)scrollTo(0,0);return}if(t.id=='stage'||t.id=='dev'||t.id=='scr'||t.id=='view'||(t.classList&&t.classList.contains('pg'))){if(t.scrollTop||t.scrollLeft){t.scrollTop=0;t.scrollLeft=0}}},true);
theme();
const valid=Array.isArray(st.nav)&&st.nav.length&&st.nav.every(s=>S[s.id]&&(!s.p||!s.p.id||P(s.p.id)));
if(valid){stack=st.nav.filter(s=>!['index','priv'].includes(s.id)||s.id=='priv');stack.forEach(s=>{if(s.id=='priv')s.id='lock'});if(!stack.length)stack=[{id:'foto',p:{}}];refresh()}else go(st.onb?'foto':'main',{},{root:1,t:'none'});
}
