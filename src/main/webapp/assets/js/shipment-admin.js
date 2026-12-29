// Bật chế độ nghiêm ngặt của JavaScript.
'use strict';
// Dùng lại nhãn, bước chuyển hợp lệ và requestJson của order-admin.js (nạp trước file này).
// Bọc trong hàm tự chạy để biến không lọt ra ngoài.
(() => {
  // main là vùng chứa cấu hình, $ là hàm tìm phần tử theo id.
  const main = document.getElementById('admin-main'), $ = id => document.getElementById(id);
  // notice: hiện hoặc ẩn thông báo.
  const notice = (text, type) => { const m = $('shipment-message'); m.hidden = !text; m.textContent = text; m.className = 'message ' + (type || ''); };
  // Form lọc vận đơn.
  const filter = $('shipment-filter');
  // Đổi trạng thái lọc thì gửi form ngay.
  filter.elements.status.addEventListener('change', () => filter.submit());
  // Kết quả của lần thao tác trước, hiện sau khi trang tải lại dữ liệu mới từ máy chủ.
  // sessionStorage giữ lời báo thành công qua lần tải lại trang.
  const done = sessionStorage.getItem('shipment-done');
  // Có lời báo thì hiện một lần rồi xóa.
  if (done) { sessionStorage.removeItem('shipment-done'); notice(done, 'success'); }
  // Chưa mở vận đơn nào thì dừng.
  const form = $('shipment-command'); if (!form) return;
  // Chặn form tự gửi khi bấm Enter.
  form.addEventListener('submit', e => e.preventDefault());
  // targets là các trạng thái được phép chuyển tới từ trạng thái hiện tại.
  const box = form.querySelector('.order-actions'), targets = shipmentTargets(form.dataset.status);
  // Đã giao hoặc đã hủy thì không còn nút nào, ẩn form.
  if (!targets.length) { form.hidden = true; return; }
  // Tạo một nút cho mỗi bước được phép.
  targets.forEach((target, index) => {
    // Nhãn tiếng Việt của nút.
    const b = document.createElement('button'); b.type = 'button'; b.textContent = SHIPMENT_ACTION[target];
    // Nút đầu là thao tác chính, nút 'Giao thất bại' tô màu cảnh báo.
    if (index > 0) b.className = target === 'FAILED' ? 'secondary danger' : 'secondary';
    // Xử lý khi bấm nút.
    b.addEventListener('click', async () => {
      // Thao tác quan trọng thì hỏi lại trước khi làm.
      if (['SHIPPED', 'DELIVERED', 'FAILED'].includes(target) && !confirm(SHIPMENT_ACTION[target] + '?')) return;
      // Khóa hết nút trong lúc chờ để không gửi hai lần.
      const all = box.querySelectorAll('button'); all.forEach(x => x.disabled = true); notice('Đang xử lý…');
      try {
        // Gọi API chuyển trạng thái, kèm mã CSRF, ID vận đơn, trạng thái đích và ghi chú.
        await requestJson(main.dataset.api, main.dataset.csrf, {action: 'transition', shipmentId: positiveId(form.dataset.id), target, reason: form.elements.reason.value.trim()});
        // Thành công: lưu lời báo rồi tải lại để lấy dữ liệu mới từ máy chủ.
        sessionStorage.setItem('shipment-done', 'Đã cập nhật: ' + SHIPMENT_LABELS[target] + '.'); location.reload();
      // Lỗi: hiện thông báo và mở lại các nút.
      } catch (e) { notice(e.message, 'error'); all.forEach(x => x.disabled = false); }
    });
    // Gắn nút vào form.
    box.append(b);
  });
})();
