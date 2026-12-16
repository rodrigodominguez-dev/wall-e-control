// Single-process OAuth bridge. Bind only to loopback behind trusted HTTPS.
import { createServer } from 'node:http'
import { createHash, randomBytes, randomInt, createCipheriv, createDecipheriv } from 'node:crypto'
import { readFileSync, writeFileSync, renameSync, mkdirSync, rmSync, existsSync } from 'node:fs'
import { join } from 'node:path'
import { pathToFileURL } from 'node:url'
const random = () => randomBytes(32).toString('hex')
const digest = x => createHash('sha256').update(x).digest('hex')
const valid = x => typeof x==='string' && /^[a-f0-9]{64}$/.test(x)
const fail = status => { throw Object.assign(new Error('request failed'), {status}) }
export function bridge({origin,dir,key,id,secret},transport=fetch,clock=Date.now){
  if(!/^https:\/\/[a-z0-9.-]+$/.test(origin||'')||!valid(key)||!id||!secret||!dir) throw Error('Missing deployment configuration')
  const redirect_uri = origin+'/oauth/callback', scope='r:devices:* x:devices:*'
  const pending=new Map(), locks=new Map(), k=Buffer.from(key,'hex')
  mkdirSync(dir,{recursive:true,mode:0o700})
  function store(file,record){
    const iv=randomBytes(12), enc=createCipheriv('aes-256-gcm',k,iv)
    enc.setAAD(Buffer.from(file))
    const bytes=Buffer.concat([iv,enc.update(JSON.stringify(record)),enc.final(),enc.getAuthTag()])
    const tmp=file+'.'+random()
    writeFileSync(tmp,bytes,{mode:0o600,flag:'wx',flush:true})
    renameSync(tmp,file)
  }
  function load(file){
    if(!existsSync(file))fail(401)
    const b=readFileSync(file),dec=createDecipheriv('aes-256-gcm',k,b.subarray(0,12))
    dec.setAAD(Buffer.from(file));dec.setAuthTag(b.subarray(-16))
    return JSON.parse(Buffer.concat([dec.update(b.subarray(12,-16)),dec.final()]).toString())
  }
  async function token(args){
    const response=await transport('https://api.smartthings.com/oauth/token',{
      method:'POST',redirect:'error',signal:AbortSignal.timeout(8000),
      headers:{Authorization:'Basic '+Buffer.from(id+':'+secret).toString('base64'),'Content-Type':'application/x-www-form-urlencoded'},
      body:new URLSearchParams({client_id:id,...args})})
    const data=await response.json()
    if(!response.ok)fail(data.error==='invalid_grant'?401:503)
    if(!data.access_token||!data.refresh_token||!(Number(data.expires_in)>60))fail(502)
    return {access:data.access_token,refresh:data.refresh_token,until:clock()+Number(data.expires_in)*1000}
  }
  async function locked(file,task){
    const prev=locks.get(file)||Promise.resolve()
    const result=prev.catch(()=>{}).then(task)
    locks.set(file,result)
    try{return await result}finally{if(locks.get(file)===result)locks.delete(file)}
  }
  return createServer(async(req,res)=>{
    res.setHeader('Cache-Control','no-store');res.setHeader('Referrer-Policy','no-referrer')
    res.setHeader('Content-Security-Policy',"default-src 'none'; frame-ancestors 'none'")
    res.setHeader('Content-Type','text/plain; charset=utf-8')
    const json=x=>{res.setHeader('Content-Type','application/json');res.end(JSON.stringify(x))}
    try{
      const {pathname,searchParams:q}=new URL(req.url,origin)
      for(const [s,r] of pending)if(r.dead<=clock())pending.delete(s)
      if(req.method==='GET'&&pathname==='/start'){
        const hash=q.get('challenge')
        if(!valid(hash)||pending.size>=100)fail(400)
        const state=random(),nonce=random()
        pending.set(state,{hash,nonce,dead:clock()+300000,used:false})
        res.setHeader('Set-Cookie','__Host-wall='+nonce+'; Max-Age=300; Secure; HttpOnly; SameSite=Lax; Path=/')
        const query=new URLSearchParams({client_id:id,response_type:'code',scope,redirect_uri,state})
        res.writeHead(302,{Location:'https://api.smartthings.com/oauth/authorize?'+query});return res.end()
      }
      if(req.method==='GET'&&pathname==='/oauth/callback'){
        const state=q.get('state'),r=pending.get(state)
        if(!r||r.used||!(req.headers.cookie||'').split(/; */).includes('__Host-wall='+r.nonce))fail(403)
        r.used=true
        if(!q.get('code')||q.has('error')){pending.delete(state);fail(403)}
        r.pair=await token({grant_type:'authorization_code',code:q.get('code'),redirect_uri})
        r.pin=String(randomInt(10000000,100000000));r.tries=0;r.dead=clock()+120000
        return res.end('Volte ao Wall-E Control e digite uma vez o código '+r.pin+'. Válido por dois minutos. Não compartilhe.')
      }
      if(req.method!=='POST'||req.headers['content-type']!=='application/json')fail(400)
      let body=''
      for await(const part of req){body+=part;if(body.length>2048)fail(413)}
      const b=JSON.parse(body)
      if(pathname==='/claim'){
        if(!valid(b.verifier))fail(403)
        for(const [s,r] of pending){
          if(!r.pin||r.hash!==digest(b.verifier))continue
          if(++r.tries>=4){pending.delete(s);fail(403)}
          if(b.pin!==r.pin)fail(403)
          pending.delete(s)
          const session=random()
          store(join(dir,digest(session)),r.pair)
          return json({session})
        }
        fail(403)
      }
      if(!valid(b.session))fail(401)
      const file=join(dir,digest(b.session))
      await locked(file,async()=>{
        if(pathname==='/disconnect'){rmSync(file,{force:true});return json({deleted:true})}
        if(pathname!=='/access')fail(404)
        let pair=load(file)
        if(pair.until-clock()<=120000||b.rejected===digest(pair.access)){
          try{pair=await token({grant_type:'refresh_token',refresh_token:pair.refresh})}
          catch(e){if(e.status===401)rmSync(file,{force:true});throw e}
          store(file,pair)
        }
        json({access:pair.access,ttl:Math.floor((pair.until-clock())/1000)})
      })
    }catch(err){res.statusCode=[400,401,403,404,413,502,503].includes(err.status)?err.status:503;res.end('Não foi possível concluir a autorização.')}
  })
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
  const e=process.env
  bridge({origin:e.PUBLIC_ORIGIN,dir:e.PRIVATE_STORE,key:e.STORAGE_KEY,id:e.ST_CLIENT_ID,secret:e.ST_CLIENT_SECRET}).listen(8741,'127.0.0.1')
}
