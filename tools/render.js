// node render.js scene:d scene:n ...       -> out/f/<scene>_<d|n>/000.png …  (one seamless loop). Size via W, H, FPS env.
// suffix :h = second scenario with the hut (out/f/<scene>_<d|n>_h), :f = somersault clips _f1 (down) and _f2 (up)
// that end exactly on frame 0 of the loop. Both combine, e.g. rain:d:hf
const {chromium}=require('playwright');const fs=require('fs'),http=require('http'),path=require('path');const FPS=+(process.env.FPS||15);
(async()=>{const root=path.join(__dirname,'../web');const srv=http.createServer((q,r)=>{const f=path.join(root,q.url.split('?')[0]);r.setHeader('content-type',f.endsWith('js')?'text/javascript':'text/html');fs.createReadStream(f).on('error',()=>{r.statusCode=404;r.end()}).pipe(r)}).listen(0);
const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});const p=await b.newPage();p.on('pageerror',e=>console.log('ERR',e.message));
await p.goto(`http://localhost:${srv.address().port}/render.html?p=1&w=${process.env.W||576}&h=${process.env.H||486}`);await p.waitForFunction('window.ready');
const png=(o,i,x)=>fs.writeFileSync(`${o}/${String(i).padStart(3,'0')}.png`,Buffer.from(x,'base64'));
for(const a of process.argv.slice(2)){const [n,d,m='']=a.split(':'),hut=m.includes('h'),base=`${path.join(__dirname,'../out/f')}/${n}_${d}${hut?'_h':''}`;
 await p.evaluate(([n,d,hut])=>s.set(n,d==='n',hut),[n,d,hut]);const L=await p.evaluate(()=>LOOPS[s.inHut?'hut':s.w.sheep]);
 if(m.includes('f')){for(const [k,dir] of [[1,1],[2,-1]]){const o=`${base}_f${k}`;fs.mkdirSync(o,{recursive:true});for(let i=0;i<20;i++)png(o,i,await p.evaluate(([t,f,dir])=>frameF(t,f,dir),[L-.96+(i+1)*.048,(i+1)/20,dir]))}}
 else{fs.mkdirSync(base,{recursive:true});const N=Math.round(L*FPS);for(let i=0;i<N;i++)png(base,i,await p.evaluate(t=>frame(t),i/N*L))}
 console.log(a)}
await b.close();srv.close()})();
