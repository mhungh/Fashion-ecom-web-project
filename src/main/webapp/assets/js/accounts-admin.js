'use strict';
const root=document.getElementById('accounts-admin'), $=id=>document.getElementById(id);
const status=$('account-status'), base=root.dataset.base, csrf=root.dataset.csrf;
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
function disable(value){
  busy=value;root.querySelectorAll('button').forEach(b=>{if(value){b.dataset.was=b.disabled?'1':'';b.disabled=true;}else b.disabled=b.dataset.was==='1';});
}
// Bảng do JSP dựng sẵn, nên sau khi thay đổi thì tải lại trang để lấy dữ liệu mới.
function reload(){sessionStorage.setItem('accountMessage','Đã cập nhật.');location.reload();}
async function run(work){
  if(busy)return;disable(true);message('Đang xử lý…');
  try{await work();reload();}
  catch(e){message(e.message.replace(/\.?$/,'.')+' Kiểm tra trạng thái trước khi thử lại.',true);disable(false);}
}
root.querySelectorAll('button[data-action]').forEach(b=>b.addEventListener('click',()=>{
  const row=b.closest('tr'),id=row.dataset.id,email=row.dataset.email,action=b.dataset.action;
  const question=action==='updateRole'?'Đổi vai trò của '+email+'? Phiên hiện tại của nhân viên sẽ hết hiệu lực.'
    :(action==='deactivate'?'Khóa ':'Mở khóa ')+email+'?';
  if(!confirm(question))return;
  if('customer' in b.dataset)run(()=>api('customers',{action,customerId:id}));
  else run(()=>api('staff',action==='updateRole'?{action,staffId:id,role:row.querySelector('select').value}:{action,staffId:id}));
}));
const form=$('staff-create');
form.addEventListener('submit',event=>{
  event.preventDefault();if(!form.reportValidity())return;
  const f=form.elements;
  if(f.password.value!==f.confirmPassword.value){message('Mật khẩu xác nhận không khớp.',true);return;}
  run(async()=>{
    try{await api('staff',{action:'create',email:f.email.value,password:f.password.value,role:f.role.value});form.reset();}
    finally{f.password.value='';f.confirmPassword.value='';}
  });
});
root.querySelectorAll('button.reload').forEach(b=>b.addEventListener('click',()=>location.reload()));
message(sessionStorage.getItem('accountMessage')||'');sessionStorage.removeItem('accountMessage');
