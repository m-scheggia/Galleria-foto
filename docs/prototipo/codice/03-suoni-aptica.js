/* ---------- suoni e aptica (scheda «Suoni e aptica», pagina 5) ---------- */
let AC;const ac=()=>{try{if(!AC){const C=window.AudioContext||window.webkitAudioContext;AC=C?new C():null}if(AC&&AC.state=='suspended')AC.resume();return AC}catch(e){return null}};
function click(t,freq,gain){const a=ac();if(!a)return;const n=Math.floor(a.sampleRate*.03),b=a.createBuffer(1,n,a.sampleRate),d=b.getChannelData(0);for(let i=0;i<n;i++)d[i]=(Math.random()*2-1)*Math.pow(1-i/n,6);const s=a.createBufferSource();s.buffer=b;const f=a.createBiquadFilter();f.type='bandpass';f.frequency.value=freq;f.Q.value=3;const g=a.createGain();g.gain.value=gain;s.connect(f);f.connect(g);g.connect(a.destination);s.start(a.currentTime+t)}
function tone(t,f1,f2,dur,gain,type){const a=ac();if(!a)return;const o=a.createOscillator(),g=a.createGain(),t0=a.currentTime+t;o.type=type||'sine';o.frequency.setValueAtTime(f1,t0);o.frequency.exponentialRampToValueAtTime(f2,t0+dur*.6);g.gain.setValueAtTime(.0001,t0);g.gain.exponentialRampToValueAtTime(gain,t0+.012);g.gain.exponentialRampToValueAtTime(.0001,t0+dur);o.connect(g);g.connect(a.destination);o.start(t0);o.stop(t0+dur+.05)}
function snd(k){
  if(k=='unlock'){click(0,3200,.9);click(.085,1900,1.1);tone(.12,660,990,.26,.18);tone(.12,1320,1980,.18,.05)}
  if(k=='lock'){click(0,1500,1);tone(.02,520,390,.14,.12)}
  if(k=='pop')tone(0,520,880,.12,.15);
  if(k=='snip'){click(0,5200,.8);click(.06,4200,.7)}
  if(k=='done'){tone(0,523,523,.18,.12);tone(.09,659,659,.18,.12);tone(.18,784,1046,.32,.14)}
}
const FB={unlock:['Sblocco cartella privata','Composition: CLICK · CLICK · THUD',[12,60,12,40,35],'unlock','Lucchetto che si apre'],
lock:['Blocco cartella','LOW_TICK + THUD leggero',[10,30,25],'lock','Scatto di chiusura'],key:['Cifra del PIN','KEYBOARD_TAP',[8]],reject:['PIN errato','REJECT',[30,50,30]],
fav:['Preferito','QUICK_RISE + CLICK',[8,30,18],'pop','Pop morbido'],long:['Pressione lunga','LONG_PRESS',[20]],tick:['Selezione trascinando','SEGMENT_TICK',[6]],
pinch:['Pizzica la griglia','GESTURE_THRESHOLD_ACTIVATE',[12,120,12]],month:['Scorrimento per data','SEGMENT_FREQUENT_TICK',[5]],slider:['Slider dell’editor','CLOCK_TICK',[5]],zero:['Slider sullo 0','CONFIRM',[18]],
snip:['Dividi clip video','CONFIRM',[14,50,14],'snip','Forbici (snip)'],snap:['Maniglia di taglio','SEGMENT_TICK',[8]],done:['Pulizia completata','SLOW_RISE → CLICK',[10,40,15,40,30],'done','Arpeggio breve'],
on:['Interruttore','TOGGLE_ON',[10]],off:['Interruttore','TOGGLE_OFF',[10]]};
function fb(k,force){const f=FB[k];if(!f)return;if(st.set.vib||force)try{navigator.vibrate&&navigator.vibrate(f[2])}catch(e){}
  let s='';if(f[3]&&(st.set.snd||force)){snd(f[3]);s=' · suono: '+f[4]}if(innerWidth<=520)return;hz.textContent='Aptica: '+f[1]+s;hz.getAnimations().forEach(a=>a.cancel());hz.animate([{opacity:1},{opacity:1,offset:.25},{opacity:0}],{duration:1400,easing:'linear'})}
