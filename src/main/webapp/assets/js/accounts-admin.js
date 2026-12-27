'use strict';
const root=document.getElementById('accounts-admin'), $=id=>document.getElementById(id);
const status=$('account-status'), adminId=root.dataset.adminId, base=root.dataset.base, csrf=root.dataset.csrf;
const pages={staff:1,customer:1}, more={staff:false,customer:false}, size=20;
const ROLE_LABELS={ADMIN:'Quản trị viên',SALES_STAFF:'Bán hàng',INVENTORY_STAFF:'Nhân viên kho'};
let busy=false;
function message(text,error=false){
  status.textContent=text;status.className=text?'message '+(error?'error':'success'):'';
}
async function api(path,body){
  const options={credentials:'same-origin',cache:'no-store'};
  if(body)Object.assign(options,{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8','X-CSRF-Token':csrf},body:new URLSearchParams(body)});
  const response=await fetch(base+path,options);
  const type=response.headers.get('Content-Type')||'';
  const result=type.includes('application/json')?await response.json():await response.text();
  if(!response.ok){
    if(response.status===401)throw new Error('Phiên hết hạn. Vui lòng đăng nhập lại.');
    throw new Error(typeof result==='object'?result.error||'Yêu cầu bị từ chối.':result.slice(0,300));
  }
  return result;
}
function cell(row,text){const td=document.createElement('td');td.textContent=text??'';row.append(td);return td;}
function button(label,fn,disabled=false){
  const b=document.createElement('button');b.type='button';b.className='secondary';b.textContent=label;b.disabled=disabled;
  if(disabled)b.dataset.fixedDisabled='1';b.addEventListener('click',()=>run(fn));return b;
}
function renderEmpty(body,cols){
  const row=document.createElement('tr'),td=cell(row,'Không có tài khoản trong trang này.');td.colSpan=cols;body.append(row);
}
function stateCell(row,active){const td=cell(row,active?'Hoạt động':'Đã khóa');td.className=active?'status-active':'status-inactive';}
function renderStaff(list){
  const body=$('staff-rows');body.replaceChildren();if(!list.length)renderEmpty(body,4);
  for(const staff of list){
    const row=document.createElement('tr'),self=String(staff.id)===adminId;
    cell(row,staff.email+(self?' (Bạn)':''));
    const roleCell=cell(row,''),select=document.createElement('select');select.setAttribute('aria-label','Vai trò của '+staff.email);select.disabled=self;
    for(const role of ['ADMIN','SALES_STAFF','INVENTORY_STAFF']){const option=document.createElement('option');option.value=role;option.textContent=ROLE_LABELS[role];select.append(option);}select.value=staff.role;
    roleCell.append(select);stateCell(row,staff.active);const actions=cell(row,'');actions.className='row-actions';
    actions.append(button('Đổi vai trò',async()=>{
      if(!confirm('Đổi vai trò của '+staff.email+'? Phiên hiện tại của nhân viên sẽ hết hiệu lực.'))return;
      await api('staff',{action:'updateRole',staffId:staff.id,role:select.value});await load('staff');
    },self));
    actions.append(button(staff.active?'Khóa':'Mở khóa',async()=>{
      if(!confirm((staff.active?'Khóa ':'Mở khóa ')+staff.email+'?'))return;
      await api('staff',{action:staff.active?'deactivate':'activate',staffId:staff.id});await load('staff');
    },self));body.append(row);
  }
}
function renderCustomers(list){
  const body=$('customer-rows');body.replaceChildren();if(!list.length)renderEmpty(body,5);
  for(const customer of list){
    const row=document.createElement('tr');cell(row,customer.fullName);cell(row,customer.email);cell(row,customer.phone||'—');stateCell(row,customer.active);
    const actions=cell(row,'');actions.append(button(customer.active?'Khóa':'Mở khóa',async()=>{
      if(!confirm((customer.active?'Khóa ':'Mở khóa ')+customer.email+'?'))return;
      await api('customers',{action:customer.active?'deactivate':'activate',customerId:customer.id});await load('customer');
    }));body.append(row);
  }
}
async function load(kind){
  const list=await api((kind==='staff'?'staff':'customers')+'?limit='+size+'&offset='+((pages[kind]-1)*size));
  if(!Array.isArray(list))throw new Error('Phản hồi không hợp lệ.');
  more[kind]=list.length===size;$(kind+'-page').textContent='Trang '+pages[kind];
  if(kind==='staff')renderStaff(list);else renderCustomers(list);
  // Nhãn cột cho giao diện điện thoại, nơi mỗi hàng hiện thành một thẻ.
  const body=$(kind+'-rows'),heads=[...body.closest('table').tHead.rows[0].cells];
  for(const row of body.rows)if(row.cells.length>1)[...row.cells].forEach((td,i)=>{td.dataset.label=heads[i].textContent;});
}
function disable(value){
  busy=value;root.querySelectorAll('button').forEach(b=>b.disabled=value||b.dataset.fixedDisabled==='1');
  if(!value)for(const kind of ['staff','customer']){$(kind+'-prev').disabled=pages[kind]===1;$(kind+'-next').disabled=!more[kind];}
}
async function run(work,done='Đã cập nhật.'){
  if(busy)return;disable(true);message('Đang xử lý…');
  try{await work();message(done);}
  catch(e){message(e.message.replace(/\.?$/,'.')+' Kiểm tra trạng thái trước khi thử lại.',true);}
  finally{disable(false);}
}
const form=$('staff-create');
form.addEventListener('submit',event=>{
  event.preventDefault();if(!form.reportValidity())return;
  const f=form.elements;
  if(f.password.value!==f.confirmPassword.value){message('Mật khẩu xác nhận không khớp.',true);return;}
  run(async()=>{
    try{await api('staff',{action:'create',email:f.email.value,password:f.password.value,role:f.role.value});form.reset();await load('staff');}
    finally{f.password.value='';f.confirmPassword.value='';}
  });
});
for(const kind of ['staff','customer']){
  $(kind+'-prev').addEventListener('click',()=>run(async()=>{if(pages[kind]>1){pages[kind]--;await load(kind);}},''));
  $(kind+'-next').addEventListener('click',()=>run(async()=>{if(more[kind]){pages[kind]++;await load(kind);}},''));
}
$('reload-staff').addEventListener('click',()=>run(()=>load('staff'),''));
$('reload-customers').addEventListener('click',()=>run(()=>load('customer'),''));
run(async()=>{await load('staff');await load('customer');},'');
