const fs=require('node:fs'),crypto=require('node:crypto'),cp=require('node:child_process')
const key=crypto.randomBytes(32).toString('hex')
const file='personal.jsonc'
if(!fs.existsSync(file)){
 const cfg=JSON.parse(fs.readFileSync('wrangler.jsonc','utf8'))
 cfg.name+='-'+crypto.randomBytes(5).toString('hex')
 cfg.workers_dev=true
 fs.writeFileSync(file,JSON.stringify(cfg,null,2))
}
function run(task,input){
 const result=cp.spawnSync('npx --yes wrangler@4 '+task+' --config personal.jsonc',{shell:true,stdio:[input?'pipe':'inherit','inherit','inherit'],input})
 if(result.status!==0)process.exit(1)
}
run('deploy')
run('secret put SANAD_TOKEN',key+'\n')
console.log('Use the https://...workers.dev address printed above and this private code in Sanad. Save it privately before closing.\n'+key)
