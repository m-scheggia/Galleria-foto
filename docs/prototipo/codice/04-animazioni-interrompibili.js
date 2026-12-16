/* ---------- animazioni interrompibili ---------- */
function freeze(el){if(!el)return;el.getAnimations().forEach(a=>{try{a.commitStyles()}catch(e){}a.cancel()})}
const nowS=el=>{const c=getComputedStyle(el);return{opacity:c.opacity,transform:c.transform}};
const txOf=el=>new DOMMatrix(getComputedStyle(el).transform).m41;
const SCL=new Set(['s','zs','p','a','ip']);
function sprA(o,to,opt={}){const k=opt.k||MS.ds.k,c=2*Math.sqrt(k)*(opt.z||MS.ds.z);cancelAnimationFrame(o._raf);o._v=o._v||{};
  if(RM){Object.assign(o,to);opt.up&&opt.up();opt.done&&opt.done();return}
  let last=performance.now();const step=n=>{const dt=Math.min(.032,Math.max(.001,(n-last)/1000));last=n;let mv=false;
    for(const q in to){const v=o._v[q]||0,nv=v+(-k*(o[q]-to[q])-c*v)*dt;o._v[q]=nv;o[q]+=nv*dt;const e=SCL.has(q)?.0015:.25;if(Math.abs(o[q]-to[q])>e||Math.abs(nv)>e*8)mv=true}
    if(!mv){for(const q in to){o[q]=to[q];o._v[q]=0}o._raf=0;opt.up&&opt.up();opt.done&&opt.done();return}
    opt.up&&opt.up();o._raf=requestAnimationFrame(step)};o._raf=requestAnimationFrame(step)}
const sprStop=o=>{if(o){cancelAnimationFrame(o._raf);o._raf=0}};
function zoomable(cont,inner,vd){const Z={zs:1,zx:0,zy:0},pt=new Map();let z0,d0,m0,base,last=0,hist=[],vm=false;const W=()=>cont.clientWidth,H=()=>cont.clientHeight;
  const up=()=>inner.style.transform=`translate(${Z.zx}px,${Z.zy}px) scale(${Z.zs})`;inner.style.transformOrigin='0 0';
  const loc=e=>{const r=cont.getBoundingClientRect(),k=r.width/cont.offsetWidth;return[(e.clientX-r.left)/k,(e.clientY-r.top)/k]};
  const clampT=(s,x,y)=>({zs:s,zx:Math.min(0,Math.max(W()-s*W(),x)),zy:Math.min(0,Math.max(H()-s*H(),y))});
  const rub=(v,lo,hi)=>v<lo?lo-(lo-v)*.35:v>hi?hi+(v-hi)*.35:v;
  cont.style.touchAction='none';
  cont.addEventListener('pointerdown',e=>{pt.set(e.pointerId,loc(e));try{cont.setPointerCapture(e.pointerId)}catch(_){}sprStop(Z);hist=[[...loc(e),performance.now()]];
    if(pt.size==2){const v=[...pt.values()];d0=Math.hypot(v[0][0]-v[1][0],v[0][1]-v[1][1]);m0=[(v[0][0]+v[1][0])/2,(v[0][1]+v[1][1])/2];z0={...Z}}else base={...Z,p:loc(e)}});
  cont.addEventListener('pointermove',e=>{if(!pt.has(e.pointerId))return;pt.set(e.pointerId,loc(e));hist.push([...loc(e),performance.now()]);if(hist.length>6)hist.shift();
    if(pt.size>=2&&d0){const v=[...pt.values()],d=Math.hypot(v[0][0]-v[1][0],v[0][1]-v[1][1]),m=[(v[0][0]+v[1][0])/2,(v[0][1]+v[1][1])/2];let sc=z0.zs*d/d0;sc=sc<1?1-(1-sc)*.45:sc>4?4+(sc-4)*.3:sc;
      const cx=(m0[0]-z0.zx)/z0.zs,cy=(m0[1]-z0.zy)/z0.zs;Z.zs=sc;Z.zx=m[0]-sc*cx;Z.zy=m[1]-sc*cy;up()}
    else if(pt.size==1&&base&&vd&&(vm||(Z.zs<=1.01&&(()=>{const q=loc(e),dx=q[0]-base.p[0],dy=q[1]-base.p[1];if(Math.abs(dy)>8&&Math.abs(dy)>Math.abs(dx)){vm=true;vd.start(base.p[1]+cont.getBoundingClientRect().top/K())}return vm})()))){vd.move(e.clientY/K())}
    else if(pt.size==1&&base&&Z.zs>1.01){const q=loc(e),dx=q[0]-base.p[0],dy=q[1]-base.p[1];Z.zx=rub(base.zx+dx,W()-Z.zs*W(),0);Z.zy=rub(base.zy+dy,H()-Z.zs*H(),0);up()}});
  const end=e=>{if(!pt.has(e.pointerId))return;const was=pt.size;pt.delete(e.pointerId);
    if(was==2){d0=0;base=null;let s2=Math.min(4,Math.max(1,Z.zs));const m=m0,cx=(m[0]-Z.zx)/Z.zs,cy=(m[1]-Z.zy)/Z.zs;const t=s2==1?{zs:1,zx:0,zy:0}:clampT(s2,Z.zx+(Z.zs-s2)*cx,Z.zy+(Z.zs-s2)*cy);sprA(Z,t,{up});return}
    if(was!=1||!base)return;if(vm){vm=false;base=null;vd.end();return}const q=loc(e),moved=Math.hypot(q[0]-base.p[0],q[1]-base.p[1]);
    if(moved<8){const n=Date.now();if(n-last<300){last=0;sprA(Z,Z.zs>1.05?{zs:1,zx:0,zy:0}:clampT(2.5,q[0]*(1-2.5),q[1]*(1-2.5)),{up})}else last=n;return}
    if(Z.zs>1.01){const nn=performance.now(),h=hist.filter(x=>nn-x[2]<100),a=h[0]||hist[0],b=h[h.length-1]||a,dt=Math.max(16,b[2]-a[2]),vx=(b[0]-a[0])/dt*1000,vy=(b[1]-a[1])/dt*1000;Z._v={zx:vx,zy:vy};sprA(Z,clampT(Z.zs,Z.zx+vx*.18,Z.zy+vy*.18),{up,k:120,z:1})}};
  cont.addEventListener('pointerup',end);cont.addEventListener('pointercancel',end);return Z}
