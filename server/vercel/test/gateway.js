// Local TLS test only. Alternate clients between two isolated relay instances.
import https from 'node:https';
import fs from 'node:fs';
import {createRelay} from '../lib/relay.js';
const folder=process.argv[2];
const instances=[createRelay(process.env),createRelay(process.env)];
let n=0;
const gateway=https.createServer({key:fs.readFileSync(folder+'/key.pem'),cert:fs.readFileSync(folder+'/crt.pem')},(req,res)=>res.end('Local test'));
gateway.on('upgrade',(req,socket,head)=>instances[(n++)%2].emit('upgrade',req,socket,head));
gateway.listen(0,'127.0.0.1',()=>console.log(gateway.address().port));
