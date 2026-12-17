'use strict';
const root=document.getElementById('inventory'),message=document.getElementById('stock-status');
root.querySelectorAll('form.stock-form').forEach(form=>form.addEventListener('submit',async event=>{
  event.preventDefault();
  const button=form.querySelector('button'),delta=Number(form.elements.delta.value);
  if(button.disabled||!form.reportValidity()||!Number.isInteger(delta)||delta===0){message.textContent='Nhập chênh lệch nguyên khác 0.';return;}
  button.disabled=true;message.textContent='Đang cập nhật…';
  try {
    const response=await fetch(root.dataset.url,{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json','X-CSRF-Token':root.dataset.csrf},body:JSON.stringify({variantId:Number(form.dataset.variant),delta})});
    const body=await response.json();
    if(!response.ok)throw new Error(body.error||'Không thể cập nhật.');
    const row=form.closest('tr');
    ['onHand','reserved','available'].forEach(key=>row.querySelector('[data-field="'+key+'"]').textContent=body[key]);
    form.reset();message.textContent='Đã cập nhật tồn kho.';
  }catch(e){message.textContent=e.message+' Hãy kiểm tra tồn trước khi thử lại.';}
  finally{button.disabled=false;}
}));
