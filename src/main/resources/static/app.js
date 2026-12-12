'use strict';
const $ = id => document.getElementById(id);
let products = [], user = null;
let cart = new Map();
try { const saved = JSON.parse(localStorage.getItem('ecommerceIntegratedCart') || '[]'); if (Array.isArray(saved)) cart = new Map(saved.filter(x => Array.isArray(x) && Number.isInteger(x[0]) && Number.isInteger(x[1]) && x[1] > 0)); } catch { cart = new Map(); }
const money = n => new Intl.NumberFormat('es-CO',{style:'currency',currency:'COP'}).format(n);
function status(message, error=false){ $('status').textContent=message; $('status').classList.toggle('error',error); }
async function api(url, method='GET', data){
 const headers={};
 if (!['GET','HEAD','OPTIONS'].includes(method)) {
  const r=await fetch('/api/auth/csrf',{credentials:'same-origin',cache:'no-store'});
  if(!r.ok) throw new Error('No se pudo obtener el token CSRF: HTTP '+r.status);
  const csrf=await r.json(); headers[csrf.headerName]=csrf.token;
 }
 if(data!==undefined) headers['Content-Type']='application/json';
 const r=await fetch(url,{method,headers,credentials:'same-origin',cache:'no-store',body:data===undefined?undefined:JSON.stringify(data)});
 if(!r.ok){const e=new Error(({400:'Datos inválidos',401:'Autenticación requerida o credenciales incorrectas',403:'Acceso denegado o token CSRF inválido',404:'Recurso no encontrado',409:'Conflicto de datos'})[r.status]||'Error del servidor'); e.status=r.status; e.message+=' (HTTP '+r.status+')'; throw e;}
 if(r.status===204)return null; const text=await r.text();return text?JSON.parse(text):null;
}
const admin=()=>Boolean(user?.roles?.includes('ROLE_ADMIN'));
function node(tag,text,cls){const el=document.createElement(tag);el.textContent=text;if(cls)el.className=cls;return el;}
function button(text,fn,cls){const b=node('button',text,cls);b.type='button';b.onclick=()=>run(b,fn);return b;}
async function run(control,fn){if(control.disabled)return;control.disabled=true;try{await fn();}catch(e){status(e.message,true);if(e.status===401){user=null;renderSession();}}finally{control.disabled=false;}}
function renderSession(){
 if($('session')) $('session').textContent=user?`${user.correo} · ${user.roles.join(', ')}`:'Sesión no iniciada';
 $('logout').hidden=!user; $('loginLink').hidden=!!user; $('registerLink').hidden=!!user; $('customerLink').hidden=!user; $('adminLink').hidden=!admin();
 const page=document.body.dataset.page;
 if(page==='admin'&&!admin()){location.replace(user?'/cliente.html':'/login.html');return;}
 if(page==='cliente'&&!user){location.replace('/login.html');return;}
 if(user&&['login','registro'].includes(page)) location.replace(admin()?'/admin.html':'/cliente.html');
}
async function session(){try{user=await api('/api/auth/me');}catch(e){user=null;if(e.status!==401)throw e;}finally{renderSession();}}
function persist(){try{localStorage.setItem('ecommerceIntegratedCart',JSON.stringify([...cart]));}catch{status('El carrito no pudo guardarse en el navegador.',true);}}
function renderCart(){const root=$('cart');if(root)root.replaceChildren();let total=0;for(const [id,q] of cart){const p=products.find(x=>x.id===id&&x.active);if(!p||p.stock<=0){cart.delete(id);continue;}const qty=Math.min(q,p.stock);cart.set(id,qty);total+=Number(p.price)*qty;const row=node('div','','line');row.append(node('strong',p.name),node('span',`${qty} × ${money(p.price)}`),button('Quitar',()=>{cart.delete(id);renderCart();},'danger'));if(root)root.append(row);}if(root&&!root.children.length)root.append(node('p','Tu carrito está vacío.'));if($('total'))$('total').textContent=money(total);$('count').textContent='('+[...cart.values()].reduce((a,b)=>a+b,0)+')';persist();}
function renderProducts(){const root=$('products');if(!root)return;root.replaceChildren();const q=$('search').value.trim().toLowerCase();const list=products.filter(p=>p.active&&(! $('available').checked||p.stock>0)&&`${p.name} ${p.description}`.toLowerCase().includes(q));for(const p of list){const card=node('article','','card');const add=button('Agregar al carrito',()=>{const qty=cart.get(p.id)||0;if(qty>=p.stock)throw new Error('No hay más existencias disponibles.');cart.set(p.id,qty+1);renderCart();status('Producto agregado al carrito.');});add.disabled=p.stock<=0;card.append(node('h3',p.name),node('p',p.description),node('p',money(p.price),'price'),node('p',`Existencias: ${p.stock}`),add);root.append(card);}if(!list.length)root.append(node('p','No hay productos que coincidan.'));}
function resetProduct(){const f=$('product');if(!f)return;f.reset();f.elements.id.value='';f.elements.active.checked=true;f.elements.active.disabled=true;}
function renderAdmin(){const root=$('adminList');if(!root)return;root.replaceChildren();if(!admin())return;for(const p of products){const row=node('div','','line');row.append(node('strong',`${p.name} · ${money(p.price)} · ${p.stock} unidades · ${p.active?'Activo':'Inactivo'}`),button('Editar',()=>{const f=$('product');for(const k of ['id','name','description','price','stock'])f.elements[k].value=p[k];f.elements.active.disabled=false;f.elements.active.checked=p.active;f.elements.name.focus();}),button('Eliminar',async()=>{if(!confirm('¿Eliminar '+p.name+'?'))return;await api('/api/productos/'+p.id,'DELETE');await load();status('Producto eliminado.');},'danger'));root.append(row);}}
async function load(){products=await api('/api/productos');renderProducts();renderCart();renderAdmin();}
function bindForm(id,fn){const f=$(id);if(!f)return;f.addEventListener('submit',e=>{e.preventDefault();run(f.querySelector('button[type="submit"],button:not([type])'),()=>fn(f));});}
bindForm('login',async f=>{await api('/api/auth/login','POST',Object.fromEntries(new FormData(f)));f.reset();await session();location.replace(admin()?'/admin.html':'/cliente.html');});
bindForm('register',async f=>{await api('/api/auth/registro','POST',Object.fromEntries(new FormData(f)));f.reset();location.assign('/login.html?registro=ok');});
$('logout').onclick=()=>run($('logout'),async()=>{await api('/api/auth/logout','POST');user=null;location.assign('/?logout=ok');});
bindForm('product',async f=>{if(!admin())throw new Error('Se requiere administrador.');const e=f.elements;const id=e.id.value;const data={name:e.name.value,description:e.description.value,price:Number(e.price.value),stock:Number(e.stock.value),active:e.active.checked};await api('/api/productos'+(id?'/'+id:''),id?'PUT':'POST',data);resetProduct();await load();status('Producto guardado.');});
if($('cancel'))$('cancel').onclick=resetProduct;if($('search'))$('search').oninput=renderProducts;if($('available'))$('available').onchange=renderProducts;if($('clear'))$('clear').onclick=()=>{cart.clear();renderCart();};resetProduct();const params=new URLSearchParams(location.search);if(params.has('registro'))status('Cuenta registrada. Ya puedes iniciar sesión.');if(params.has('logout'))status('Sesión cerrada.');
(async()=>{try{await session();}catch(e){status(e.message,true);}try{await load();}catch(e){status(e.message,true);}})();
