let token='',challenge='';
const out=x=>document.getElementById('out').textContent=typeof x==='string'?x:JSON.stringify(x,null,2);
async function api(path,method='GET',body=null,auth=true){let h={};if(auth&&token)h.Authorization='Bearer '+token;if(body instanceof FormData){}else if(body){h['Content-Type']='application/json';body=JSON.stringify(body)}let r=await fetch(path,{method,headers:h,body});let t=await r.text();let d;try{d=JSON.parse(t)}catch{d=t}if(!r.ok)throw d;return d}
async function register(){try{out(await api('/api/auth/register','POST',{username:ru.value,password:rp.value,email:re.value,organization:ro.value},false))}catch(e){out(e)}}
async function login(){try{let d=await api('/api/auth/login','POST',{username:lu.value,password:lp.value},false);challenge=d.challengeToken||'';if(d.token)token=d.token;out(d)}catch(e){out(e)}}
async function verify(){try{let d=await api('/api/auth/2fa/verify','POST',{challengeToken:challenge,code:otp.value},false);token=d.token;out('2FA verified. Token stored in this page memory only.')}catch(e){out(e)}}
async function setup(){try{out(await api('/api/auth/2fa/setup','POST'))}catch(e){out(e)}}
async function enable(){try{out(await api('/api/auth/2fa/enable','POST',{code:enablecode.value}))}catch(e){out(e)}}
async function upload(){try{let f=document.getElementById('file').files[0];let fd=new FormData();fd.append('file',f);out(await api('/api/documents','POST',fd));}catch(e){out(e)}}
async function loadDocs(){try{let d=await api('/api/documents');document.getElementById('docs').innerHTML=d.map(x=>`<p>${escapeHtml(x.name)} (${x.size} bytes) — SHA256 ${x.sha256} <a href="#" onclick="downloadDoc(${x.id});return false">Download</a></p>`).join('');out('Loaded '+d.length+' documents')}catch(e){out(e)}}
async function downloadDoc(id){try{let r=await fetch('/api/documents/'+id+'/download',{headers:{Authorization:'Bearer '+token}});if(!r.ok)throw await r.text();let b=await r.blob(),u=URL.createObjectURL(b),a=document.createElement('a');a.href=u;a.download='document-'+id;a.click();URL.revokeObjectURL(u)}catch(e){out(e)}}
function escapeHtml(s){return s.replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
