import assert from 'node:assert/strict'
import { once } from 'node:events'
import { mkdtempSync, rmSync, readdirSync, readFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { randomBytes,createHash } from 'node:crypto'
import { bridge } from './broker.mjs'
const rand=()=>randomBytes(32).toString('hex')
const hash=x=>createHash('sha256').update(x).digest('hex')
const config={origin:'https://test.invalid',dir:mkdtempSync(join(tmpdir(),'robot-oauth-')),key:rand(),secret:rand(),id:rand()}
let now=0, exchanges=0, access, refresh,server,url
const provider=async(endpoint,{body})=>{
  assert.equal(endpoint,'https://api.smartthings.com/oauth/token')
  if(exchanges)assert.equal(body.get('refresh_token'),refresh)
  else assert.equal(body.get('grant_type'),'authorization_code')
  exchanges++;access=rand();refresh=rand()
  return {ok:true,json:async()=>({access_token:access,refresh_token:refresh,expires_in:3600})}
}
async function open(){
  server=bridge(config,provider,()=>now).listen(0,'127.0.0.1')
  await once(server,'listening');url='http://127.0.0.1:'+server.address().port
}
function close(){server.close();server.closeAllConnections()}
const post=(path,fields)=>fetch(url+path,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(fields)})
try{
  await open()
  const verifier=rand()
  const start=await fetch(url+'/start?challenge='+hash(verifier),{redirect:'manual'})
  const location=new URL(start.headers.get('location'))
  assert.equal(location.origin,'https://api.smartthings.com')
  const cookie=start.headers.get('set-cookie').split(';')[0]
  const callback=url+'/oauth/callback?code=test&state='+location.searchParams.get('state')
  assert.equal((await fetch(callback)).status,403)
  const text=await (await fetch(callback,{headers:{cookie}})).text()
  const pin=text.match(/[0-9]{8}/)[0]
  assert.equal((await fetch(callback,{headers:{cookie}})).status,403)
  assert.equal((await post('/claim',{verifier:rand(),pin})).status,403)
  const {session}=await (await post('/claim',{verifier,pin})).json()
  assert.equal((await post('/claim',{verifier,pin})).status,403)
  const stored=readFileSync(join(config.dir,readdirSync(config.dir)[0]))
  for(const field of [access,refresh,session])assert.equal(stored.includes(field),false)
  close();await open()
  const read=async(extra={})=>(await post('/access',{session,...extra})).json()
  assert.equal((await read()).access,access)
  now=3500000
  const results=await Promise.all([read(),read()])
  assert.equal(exchanges,2)
  assert.equal(results[0].access,results[1].access)
  const rejected=hash(access)
  await read({rejected});await read({rejected})
  assert.equal(exchanges,3)
  await post('/disconnect',{session})
  assert.equal((await post('/access',{session})).status,401)
  console.log('OAuth loopback OK: callback, claim, restart, encrypted storage, rotation, concurrent access, disconnect')
}finally{if(server)close();rmSync(config.dir,{recursive:true,force:true})}
