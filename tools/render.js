// node render.js szene:d szene:n ...  -> out/f/<szene>_<d|n>/000.png …
const {chromium}=require('playwright');const fs=require('fs'),http=require('http'),path=require('path');const FPS=15;
(async()=>{const root=path.join(__dirname,'../web');const srv=http.createServer((q,r)=>{const f=path.join(root,q.url.split('?')[0]);r.setHeader('content-type',f.endsWith('js')?'text/javascript':'text/html');fs.createReadStream(f).on('error',()=>{r.statusCode=404;r.end()}).pipe(r)}).listen(0);
const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});const p=await b.newPage();p.on('pageerror',e=>console.log('ERR',e.message));
await p.goto(`http://localhost:${srv.address().port}/render.html?p=1&w=576&h=486`);await p.waitForFunction('window.ready');
for(const a of process.argv.slice(2)){const [n,d]=a.split(':');const o=`${path.join(__dirname,'../out/f')}/${n}_${d}`;fs.mkdirSync(o,{recursive:true});await p.evaluate(([n,d])=>s.set(n,d==='n'),[n,d]);
const L=await p.evaluate(n=>LOOPS[WEATHER[n].sheep],n),N=Math.round(L*FPS);for(let i=0;i<N;i++)fs.writeFileSync(`${o}/${String(i).padStart(3,'0')}.png`,Buffer.from(await p.evaluate(t=>frame(t),i/N*L),'base64'));console.log(a)}
await b.close();srv.close()})();
