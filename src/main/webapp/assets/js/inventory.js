// Bật chế độ nghiêm ngặt để phát hiện lỗi như gán biến chưa khai báo.
'use strict';
// Tìm vùng chứa cấu hình API và vùng thông báo do JSP tạo ra.
const root=document.getElementById('inventory'),message=document.getElementById('stock-status');
const say=(text,type='')=>{message.hidden=!text;message.textContent=text;message.className='message '+type;};
// Gắn hàm xử lý gửi biểu mẫu cho từng dòng kho. async cho phép chờ phản hồi.
root.querySelectorAll('form.stock-form').forEach(form=>form.addEventListener('submit',async event=>{
  // Ngăn trình duyệt gửi form mặc định làm tải lại trang.
  event.preventDefault();
  // Lấy nút của đúng dòng đang sửa và chuyển giá trị nhập từ chuỗi thành số.
  const button=form.querySelector('button'),delta=Number(form.elements.delta.value);
  // Dừng khi đang gửi, trường nhập không hợp lệ, số không nguyên hoặc không thay đổi tồn.
  if(button.disabled||!form.reportValidity()||!Number.isInteger(delta)||delta===0){say('Nhập chênh lệch là số nguyên khác 0.','error');return;}
  // Khóa nút trong lúc chờ để hạn chế gửi trùng.
  button.disabled=true;say('Đang cập nhật…');
  // Mỗi lần điều chỉnh có một mã riêng. Mất phản hồi rồi bấm lại cùng số thì dùng lại mã cũ để máy chủ không cộng hai lần.
  if(form.dataset.sentDelta!==String(delta)){form.dataset.requestId=crypto.randomUUID();form.dataset.sentDelta=String(delta);}
  // Xử lý chung lỗi mạng, lỗi đọc JSON và lỗi do API trả về.
  try {
    // POST ID biến thể cùng delta dạng JSON. Gửi cookie cùng nguồn và mã CSRF trong header.
    const response=await fetch(root.dataset.url,{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json','X-CSRF-Token':root.dataset.csrf},body:JSON.stringify({requestId:form.dataset.requestId,variantId:Number(form.dataset.variant),delta,reason:form.elements.reason.value.trim()})});
    // Chờ trình duyệt chuyển nội dung JSON thành đối tượng JavaScript.
    const body=await response.json();
    // fetch vẫn trả phản hồi khi HTTP báo lỗi nên cần kiểm tra ok trước khi sửa bảng.
    if(!response.ok)throw new Error(response.status===401?'Phiên đăng nhập đã hết hạn.':body.error||'Không thể cập nhật.');
    // Tìm dòng tr gần nhất chứa biểu mẫu vừa gửi.
    const row=form.closest('tr');
    // Đọc ba giá trị máy chủ trả về và thay chữ ở ô có data-field tương ứng.
    ['onHand','reserved','available'].forEach(key=>row.querySelector('[data-field="'+key+'"]').textContent=body[key]);
    // Xóa chênh lệch đã nhập và báo cập nhật thành công.
    delete form.dataset.sentDelta;logAdjustment(row.querySelector('strong').textContent,delta,form.elements.reason.value.trim());form.reset();mark(row);say('Đã cập nhật '+row.querySelector('strong').textContent+': còn '+body.onHand+' trong kho.','success');
  // Báo lỗi và nhắc kiểm tra vì mất phản hồi không chứng minh giao dịch đã thất bại.
  }catch(e){say(e.message.replace(/\.?$/,'.')+' Hãy kiểm tra tồn trước khi thử lại.','error');}
  // Luôn mở lại nút dù thao tác thành công hay có lỗi.
  finally{button.disabled=false;}
}));

// Đánh dấu hàng sắp hết và lọc bảng ngay trên trình duyệt.
function mark(row){
  const cell=row.querySelector('[data-field="available"]'),left=Number(cell.textContent),low=left<=Number(root.dataset.low);
  row.dataset.low=low?'1':'';cell.className=low?'stock-low':'';cell.title=left===0?'Hết hàng':low?'Sắp hết hàng':'';
  let tag=cell.parentElement.querySelector('small');if(!tag){tag=document.createElement('small');tag.className='stock-tag';cell.after(tag);}
  tag.textContent=left===0?'Hết hàng':low?'Sắp hết':'';
}
const table=document.getElementById('stock-rows');
if(table){
  const rows=[...table.rows],search=document.getElementById('stock-search'),low=document.getElementById('stock-low');
  rows.forEach(mark);low.checked=new URLSearchParams(location.search).get('low')==='1';
  const apply=()=>{const word=search.value.trim().toLocaleLowerCase('vi');let shown=0;
    rows.forEach(r=>{r.hidden=!((!low.checked||r.dataset.low)&&r.cells[0].textContent.toLocaleLowerCase('vi').includes(word));if(!r.hidden)shown++;});
    document.getElementById('stock-count').textContent=shown+' / '+rows.length+' mặt hàng';document.getElementById('stock-empty').hidden=shown>0;};
  search.addEventListener('input',apply);low.addEventListener('change',apply);apply();
}
// Thêm dòng vừa chỉnh lên đầu lịch sử để không phải tải lại trang.
function logAdjustment(sku,delta,reason){
  const row=document.createElement('tr'),now=new Date().toLocaleString('en-GB',{timeZone:'Asia/Ho_Chi_Minh',day:'2-digit',month:'2-digit',year:'numeric',hour:'2-digit',minute:'2-digit'}).replace(',','');
  [['Lúc',now],['SKU',sku],['Chênh lệch',(delta>0?'+':'')+delta],['Người chỉnh','Bạn'],['Lý do',reason||'—']].forEach(([label,text])=>{
    const td=document.createElement('td');td.dataset.label=label;td.textContent=text;if(label==='Chênh lệch')td.className='num';row.append(td);});
  document.getElementById('adjustment-rows').prepend(row);document.getElementById('adjustment-empty').hidden=true;
}
