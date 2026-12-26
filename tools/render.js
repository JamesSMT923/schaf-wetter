// node render.js szene:d szene:n ...       -> out/f/<szene>_<d|n>/000.png …  (eine nahtlose Schleife)
// Zusatz :h = zweites Szenario mit Hütte (out/f/<szene>_<d|n>_h), :f = Purzelbaum-Clips _f1 (nach unten) und _f2 (nach oben),
// die genau auf Bild 0 der Schleife enden. Beides kombinierbar, z. B. rain:d:hf
const {chromium}=require('playwright');const fs=require('fs'),http=require('http'),path=require('path');const FPS=15;
(async()=>{const root=path.join(__dirname,'../web');const srv=http.createServer((q,r)=>{const f=path.join(root,q.url.split('?')[0]);r.setHeader('content-type',f.endsWith('js')?'text/javascript':'text/html');fs.createReadStream(f).on('error',()=>{r.statusCode=404;r.end()}).pipe(r)}).listen(0);
const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});const p=await b.newPage();p.on('pageerror',e=>console.log('ERR',e.message));
await p.goto(`http://localhost:${srv.address().port}/render.html?p=1&w=576&h=486`);await p.waitForFunction('window.ready');
const png=(o,i,x)=>fs.writeFileSync(`${o}/${String(i).padStart(3,'0')}.png`,Buffer.from(x,'base64'));
for(const a of process.argv.slice(2)){const [n,d,m='']=a.split(':'),hut=m.includes('h'),base=`${path.join(__dirname,'../out/f')}/${n}_${d}${hut?'_h':''}`;
 await p.evaluate(([n,d,hut])=>s.set(n,d==='n',hut),[n,d,hut]);const L=await p.evaluate(()=>LOOPS[s.inHut?'hut':s.w.sheep]);
 if(m.includes('f')){for(const [k,dir] of [[1,1],[2,-1]]){const o=`${base}_f${k}`;fs.mkdirSync(o,{recursive:true});for(let i=0;i<20;i++)png(o,i,await p.evaluate(([t,f,dir])=>frameF(t,f,dir),[L-.96+(i+1)*.048,(i+1)/20,dir]))}}
 else{fs.mkdirSync(base,{recursive:true});const N=Math.round(L*FPS);for(let i=0;i<N;i++)png(base,i,await p.evaluate(t=>frame(t),i/N*L))}
 console.log(a)}
await b.close();srv.close()})();
