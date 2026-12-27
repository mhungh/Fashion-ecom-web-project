'use strict';
const root = document.getElementById('admin-catalog');
const $ = id => document.getElementById(id);
const forms = {categories: $('category-form'), products: $('product-form'), variants: $('variant-form-admin'), images: $('image-form')};
const base = root.dataset.base, csrf = root.dataset.csrf;
let page = 1, selectedProduct = null, busy = false, hasNext = false;
function status(text, error = false) { $('status').textContent = text; $('status').classList.toggle('error', error); }
async function api(path, body) {
  const options = {credentials:'same-origin',cache:'no-store'};
  if (body !== undefined) Object.assign(options,{method:'POST',headers:{'Content-Type':'application/json','X-CSRF-Token':csrf},body:JSON.stringify(body)});
  const response = await fetch(base + path, options);
  if (!response.ok) {
    let message='Yêu cầu thất bại ('+response.status+').';
    try { message=(await response.json()).error || message; } catch (_) {}
    throw new Error(message);
  }
  return response.status === 204 ? null : response.json();
}
function control(form, name) { return form.elements.namedItem(name); }
function val(form, name) { return control(form,name).value; }
function fill(form,data) {
  for(const [name,value] of Object.entries(data)){
    const input=control(form,name);
    if(input) { if(input.type==='checkbox') input.checked=Boolean(value); else input.value=value??''; }
  }
}
function num(form,name) { return Number(val(form,name)); }
function id(form) { return val(form,'id') ? num(form,'id') : null; }
function flag(form,name) { return control(form,name).checked; }
function action(label,callback,done) {
  const b=document.createElement('button'); b.type='button'; b.className='secondary'; b.textContent=label;
  b.addEventListener('click',()=>run(callback,done)); return b;
}
function noImage(text){const box=document.createElement('span');box.className='no-image';box.textContent=text;return box;}
function record(container,text,edit,remove,image,done,detail,thumb) {
  const row=document.createElement('div');row.className='record';
  if(image && image.startsWith('https://')) { const img=document.createElement('img');img.src=image;img.alt='';img.referrerPolicy='no-referrer';img.loading='lazy';img.addEventListener('error',()=>img.replaceWith(noImage('Ảnh lỗi')));row.append(img); }
  else if(thumb)row.append(noImage('Chưa có ảnh'));
  const name=document.createElement('span');name.textContent=text;
  if(detail){const small=document.createElement('small');small.textContent=detail;name.append(small);}
  row.append(name,action('Sửa',edit,done));
  if(remove)row.append(action('Xóa',remove));container.append(row);
}
function setBusy(value) {
  busy=value; root.querySelectorAll('button').forEach(b=>b.disabled=value);
  if(!value){$('prev').disabled=page<=1;$('next').disabled=!hasNext;}
}
async function run(fn, done='Đã cập nhật.') {
  if(busy)return;setBusy(true);status('Đang xử lý…');
  try { await fn(); status(done); }
  catch(e){status(e.message||'Không thể kết nối. Kiểm tra trước khi thử lại.',true);}
  finally{setBusy(false);}
}
async function categories() {
  const list=await api('categories');
  $('category-list').replaceChildren();
  const select=control(forms.products,'categoryId'), previous=select.value; select.replaceChildren();
  for(const c of list) {
    record($('category-list'),c.name+(c.active?'':' (ẩn)'),()=>fill(forms.categories,c));
    const option=document.createElement('option');option.value=String(c.id);option.textContent=c.name+(c.active?'':' (ẩn)');select.append(option);
  }
  if(Array.from(select.options).some(o=>o.value===previous))select.value=previous;
}
let productRequest=0;
async function products() {
  const mine=++productRequest;
  const data=await api('products?'+new URLSearchParams({q:$('product-search').value.trim(),page:String(page),size:'20'}));
  if(mine!==productRequest)return; // đã có lần tìm mới hơn
  page=data.page;hasNext=page*data.size<data.total;
  $('product-list').replaceChildren();$('page-number').textContent=String(page);
  $('product-count').textContent=data.total+' sản phẩm';
  for(const p of data.rows){
    const price=p.price==null?'chưa có giá':'từ '+new Intl.NumberFormat('vi-VN').format(p.price)+' ₫';
    record($('product-list'),p.name+(p.active?'':' (nháp/ẩn)'),()=>selectProduct(p.id),null,p.imageUrl,'',
      p.categoryName+' · '+p.variants+' biến thể · '+price,true);
  }
  if(!busy){$('prev').disabled=page<=1;$('next').disabled=!hasNext;}
}
async function selectProduct(idValue) {
  const product=await api('products?id='+idValue);
  const [variants,images]=await Promise.all([api('variants?productId='+idValue),api('product-images?productId='+idValue)]);
  selectedProduct=idValue; fill(forms.products,product); $('selected-title').textContent=product.name;
  $('product-editor').hidden=false;
  $('variant-list').replaceChildren();$('image-list').replaceChildren();
  forms.variants.reset();forms.images.reset();
  for(const row of variants) {
    const v=row.variant;
    record($('variant-list'),v.sku+' · '+v.color+'/'+v.size+' · '+v.price+' ₫ · còn '+row.available+(v.active?'':' · ẩn'),()=>{
      fill(forms.variants,v);control(forms.variants,'sku').readOnly=true;
    });
  }
  for(const img of images)record($('image-list'),(img.primary?'Ảnh chính · ':'')+'Thứ tự '+img.sortOrder,
    ()=>fill(forms.images,img),async()=>{
      if(!confirm('Xóa ảnh này khỏi sản phẩm?'))return;
      await api('product-images',{action:'delete',id:img.id,productId:selectedProduct});
      await selectProduct(selectedProduct);
    },img.imageUrl);
}
function bind(form,handler) {
  form.addEventListener('submit',ev=>{ev.preventDefault();if(form.reportValidity())run(()=>handler(form));});
  form.addEventListener('reset',()=>{
    // Reset hidden edit ID after the browser restores default values.
    queueMicrotask(()=>{control(form,'id').value='';if(form===forms.variants)control(form,'sku').readOnly=false;});
    if(form===forms.products){selectedProduct=null;$('product-editor').hidden=true;}
  });
}
bind(forms.categories,async f=>{await api('categories',{id:id(f),name:val(f,'name'),active:flag(f,'active')});f.reset();await categories();});
bind(forms.products,async f=>{const result=await api('products',{id:id(f),categoryId:num(f,'categoryId'),name:val(f,'name'),description:val(f,'description'),active:flag(f,'active')});await products();await selectProduct(result.id);});
bind(forms.variants,async f=>{if(!selectedProduct)return;await api('variants',{id:id(f),productId:selectedProduct,sku:val(f,'sku'),variantName:val(f,'variantName'),size:val(f,'size'),color:val(f,'color'),price:val(f,'price'),active:flag(f,'active')});await selectProduct(selectedProduct);});
bind(forms.images,async f=>{if(!selectedProduct)return;await api('product-images',{action:'save',id:id(f),productId:selectedProduct,imageUrl:val(f,'imageUrl'),sortOrder:num(f,'sortOrder'),primary:flag(f,'primary')});await selectProduct(selectedProduct);});
$('prev').addEventListener('click',()=>run(async()=>{if(page>1){page--;await products();}},''));
$('next').addEventListener('click',()=>run(async()=>{if(hasNext){page++;await products();}},''));
let typing;
$('product-search').addEventListener('input',()=>{clearTimeout(typing);typing=setTimeout(()=>{page=1;products().catch(e=>status(e.message,true));},300);});
run(async()=>{await categories();await products();},'');
