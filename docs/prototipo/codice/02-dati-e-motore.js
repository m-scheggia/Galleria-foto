{
const $=(s,r=document)=>r.querySelector(s),$$=(s,r=document)=>[...r.querySelectorAll(s)];
const RM=matchMedia('(prefers-reduced-motion: reduce)').matches;
const ic=(n,f,st)=>`<span class="ms${f?' f':''}" aria-hidden="true"${st?` style="${st}"`:''}>${n}</span>`;
const esc=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const scr=$('#scr'),view=$('#view'),OV=$('#ov'),hz=$('#hz');
/* Material 3 Expressive: molle (rigidità, smorzamento) per le animazioni guidate da JS, curve linear() per quelle dichiarative */
const MS={fs:{k:800,z:.6},ds:{k:380,z:.8},ss:{k:200,z:.8},fe:{k:3800,z:1},de:{k:1600,z:1},se:{k:800,z:1},pg:{k:400,z:1}};
const SD={f: 348, s: 412, l: 568};
const SP={f:"linear(0,0.0193,0.0709,0.1457,0.2359,0.3348,0.4369,0.5376,0.6335,0.7221,0.8017,0.8713,0.9305,0.9794,1.0184,1.0482,1.0697,1.0839,1.0919,1.0947,1.0934,1.089,1.0821,1.0738,1.0645,1.0548,1.0452,1.0361,1.0275,1.0199,1.0131,1.0074,1.0026,0.9988,0.9958,0.9937,0.9922,0.9914,0.991,0.9911,0.9915,0.9921,0.9929,0.9938,0.9947,0.9956,0.9965,0.9973,1)",s:"linear(0,0.0128,0.0468,0.0961,0.1561,0.2226,0.2925,0.3634,0.4332,0.5005,0.5642,0.6237,0.6784,0.7281,0.7728,0.8126,0.8477,0.8782,0.9045,0.927,0.946,0.9619,0.975,0.9856,0.9941,1.0007,1.0057,1.0095,1.0121,1.0138,1.0148,1.0151,1.0151,1.0146,1.0139,1.0131,1.0121,1.011,1.01,1.0089,1.0079,1.0069,1.006,1.0051,1.0043,1.0036,1.003,1.0025,1)",l:"linear(0,0.0128,0.0468,0.0962,0.1561,0.2226,0.2926,0.3635,0.4333,0.5006,0.5643,0.6238,0.6785,0.7282,0.7729,0.8127,0.8477,0.8783,0.9046,0.9271,0.9461,0.962,0.975,0.9856,0.9941,1.0007,1.0058,1.0095,1.0121,1.0138,1.0148,1.0151,1.0151,1.0146,1.0139,1.0131,1.0121,1.011,1.01,1.0089,1.0079,1.0069,1.006,1.0051,1.0043,1.0036,1.003,1.0025,1)",e:'cubic-bezier(.2,.9,.25,1)'};
const SDE={};const an=(el,k,o={})=>{if(!el)return;const e=o.easing||SP.s,d=SDE[e]||o.duration||400;return el.animate(k,Object.assign({},o,{easing:e,duration:RM?Math.min(120,d):d}))};

Object.assign(SDE,{[SP.f]:SD.f,[SP.s]:SD.s,[SP.l]:SD.l});
const DAY={d15:['Oggi','mar 15 dic','Dicembre 2026'],d12:['Sabato 12 dicembre','','Dicembre 2026'],d9:['Mercoledì 9 dicembre','','Dicembre 2026'],n28:['Sabato 28 novembre','','Novembre 2026'],n14:['Sabato 14 novembre','','Novembre 2026'],o3:['Sabato 3 ottobre','','Ottobre 2026']};
const DORD=Object.keys(DAY),HOUR={d15:'13:05',d12:'18:42',d9:'09:20',n28:'11:47',n14:'20:15',o3:'19:02'};
const RAW=`cane|Cane in giardino|d15||cane animali olivo giardino||b
cibo|Pranzo|d15||cibo pranzo||
festa|Video festa|d15||festa video|0:42|
doc|Screenshot|d15||screenshot testo documento||s
gatto|Escursione|d15||gatto animali escursione||f
ritratto|Selfie al parco|d15||selfie persone giulia||e
tramonto|Tramonto sul Tago|d12|Lisbona|tramonti tramonto fiume||f
citta|Alfama|d12|Lisbona|città tramonto||
mare|Praia da Adraga|d12|Cascais|mare spiaggia giulia video|1:15|
ritratto|Ritratto di Giulia|d12|Lisbona|giulia persone ritratto||
lago|Fiume all'alba|d12|Lisbona|fiume alba||
fiori|Fiori al mercato|d12|Lisbona|fiori mercato||f
notte|Notte a Belém|d12|Belém|notte stelle||
deserto|Dune di Costa|d12|Lisbona|dune spiaggia||
doc|Scontrino ristorante|d12|Belém|scontrino scontrini ristorante testo documento||s
cibo|Pastéis de nata|d12|Belém|cibo dolci||
citta|Palazzi di Sintra|d12|Sintra|città sintra||
mare|Spiaggia di Cascais|d12|Cascais|mare spiaggia||
neve|Neve in città|d9||neve inverno||
monti|Montagne|d9||montagna||
bosco|Bosco|d9||bosco alberi||
cibo|Cena|d9||cibo cena||
doc|Biglietto del treno|d9||biglietto documento testo||s
monti|Tre Cime|n28|Dolomiti|montagna dolomiti neve||
neve|Rifugio|n28|Dolomiti|neve rifugio montagna||
ritratto|Giulia sulla neve|n28|Dolomiti|giulia persone neve||f
cane|Olivo nella neve|n28|Dolomiti|olivo cane animali neve||
festa|Discesa in slittino|n28|Dolomiti|neve video|0:58|
festa|Compleanno di Marco|n14||marco festa persone video|2:08|
cibo|Torta|n14||cibo torta dolci||
ritratto|Marco|n14||marco persone ritratto||
mare|Cala Goloritzé|o3|Sardegna|mare spiaggia sardegna||f
deserto|Dune di Piscinas|o3|Sardegna|dune sardegna||
tramonto|Tramonto ad Alghero|o3|Sardegna|tramonti tramonto sardegna||
fiori|Oleandri|o3|Sardegna|fiori||
doc|Carta d'identità|n14||ID documento||pd
ritratto|Ritratto|n14||persone||p
lago|Lago|o3||lago||p
festa|Festa a sorpresa|n14||video|2:08|p
doc|Tessera sanitaria|n14||TS documento||pd
fiori|Fiori|o3||fiori||p
notte|Notte|o3||notte||p
deserto|Dune|o3||dune||p
cibo|Torta|n14||cibo||p
doc|Screenshot|d15||screenshot||st2
doc|Screenshot|d15||screenshot||st2
cane|Foto sfocata|d12||sfocata||st1
cibo|Foto mossa|d12||cibo||st1
tramonto|Tramonto simile|d12||tramonto||st18
tramonto|Tramonto simile|d12||tramonto||t18
citta|Città|d9||città||t21
festa|Video|d9||video|0:31|t24
lago|Fiume|d9||fiume||t25
notte|Notte|d9||notte||t27
neve|Neve|d9||neve||t28`;
const PEOPLE={giulia:['Giulia','ritratto',''],olivo:['Olivo','cane',''],marco:['Marco','ritratto','hue-rotate(160deg)'],ada:['Nonna Ada','ritratto','hue-rotate(260deg) saturate(.6)']};
const KEY='rullino-proto-v1';
function init(){
  let n=0;const ph=RAW.split('\n').map(l=>{const[a,t,d,pl,tg,v,fl]=l.split('|'),tr=/t(\d+)/.exec(fl);n++;
    return{id:'p'+n,ph:a,t,d,pl,tg:tg.split(' '),v:v||'',f:fl.includes('f'),s:fl.includes('s'),e:fl.includes('e'),b:fl.includes('b'),p:fl.includes('p'),doc:fl.includes('d'),tr:tr?+tr[1]:null,fx:fl.includes('st1')&&a=='cane'?'blur(1.5px)':'',mb:v?Math.round(40+(n*37)%150):+(2+(n*7)%40/10).toFixed(1)}});
  const ids=f=>ph.filter(x=>!x.p&&x.tr==null&&f(x)).map(x=>x.id);
  return{v:1,ph,cols:4,flt:'Tutto',onb:false,nav:null,desc:{},recent:['scontrino ristorante','Giulia mare','neve'],idx:88,
    set:{dyn:false,theme:'dark',vib:true,snd:true,lock:'Subito, appena esci'},cleaned:false,
    al:[{n:'Lisbona 2026',ph:'tramonto',sh:'s-cookie9',ids:ids(x=>x.d=='d12')},{n:'Olivo',ph:'cane',sh:'s-flower',ids:ids(x=>x.tg.includes('olivo'))},{n:'Ricette di casa',ph:'cibo',sh:'arch',ids:ids(x=>x.tg.includes('cibo'))},{n:'Montagna',ph:'monti',sh:'s-clover',ids:ids(x=>x.tg.includes('montagna')||x.tg.includes('neve'))}]};
}
let st;try{st=JSON.parse(localStorage.getItem(KEY))}catch(e){}
if(!st||st.v!==1)st=init();
const save=()=>{try{localStorage.setItem(KEY,JSON.stringify(st))}catch(e){}};
const P=id=>st.ph.find(x=>x.id==id);
const vis=()=>st.ph.filter(x=>!x.p&&x.tr==null);
const mbs=xs=>{const m=xs.reduce((a,x)=>a+(+x.mb||0),0);return m>1000?(m/1000).toFixed(1).replace('.',',')+' GB':m.toFixed(1).replace('.',',')+' MB'};
const secs=v=>{const[m,s]=v.split(':');return +m*60+ +s},fmt=t=>{t=Math.max(0,t);return Math.floor(t/60)+':'+String(Math.floor(t%60)).padStart(2,'0')};
