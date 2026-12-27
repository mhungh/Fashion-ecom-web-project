'use strict';
// Dùng lại nhãn, bước chuyển hợp lệ và requestJson của order-admin.js (nạp trước file này).
(() => {
  const main = document.getElementById('admin-main'), $ = id => document.getElementById(id);
  const notice = (text, type) => { const m = $('shipment-message'); m.hidden = !text; m.textContent = text; m.className = 'message ' + (type || ''); };
  document.querySelectorAll('[data-shipment-state]').forEach(b => {
    b.dataset.state = b.dataset.shipmentState; b.textContent = SHIPMENT_LABELS[b.dataset.state] || b.dataset.state;
  });
  const filter = $('shipment-filter'), search = $('shipment-search'), rows = [...$('shipment-rows').rows];
  Object.entries(SHIPMENT_LABELS).forEach(([value, text]) => filter.append(new Option(text, value)));
  const wanted = new URLSearchParams(location.search).get('status');
  if (wanted in SHIPMENT_LABELS) filter.value = wanted;
  function apply() {
    const word = search.value.trim().toLocaleLowerCase('vi'); let shown = 0;
    rows.forEach(r => { r.hidden = !((!filter.value || r.dataset.status === filter.value) && r.textContent.toLocaleLowerCase('vi').includes(word)); if (!r.hidden) shown++; });
    $('shipment-count').textContent = shown + ' / ' + rows.length + ' vận đơn gần đây (tối đa 100).';
    $('shipment-empty').hidden = shown > 0;
  }
  filter.addEventListener('change', apply); search.addEventListener('input', apply); apply();
  // Kết quả của lần thao tác trước, hiện sau khi trang tải lại dữ liệu mới từ máy chủ.
  const done = sessionStorage.getItem('shipment-done');
  if (done) { sessionStorage.removeItem('shipment-done'); notice(done, 'success'); }
  const form = $('shipment-command'); if (!form) return;
  form.addEventListener('submit', e => e.preventDefault());
  const box = form.querySelector('.order-actions'), targets = shipmentTargets(form.dataset.status);
  if (!targets.length) { form.hidden = true; return; }
  targets.forEach((target, index) => {
    const b = document.createElement('button'); b.type = 'button'; b.textContent = SHIPMENT_ACTION[target];
    if (index > 0) b.className = target === 'FAILED' ? 'secondary danger' : 'secondary';
    b.addEventListener('click', async () => {
      if (['SHIPPED', 'DELIVERED', 'FAILED'].includes(target) && !confirm(SHIPMENT_ACTION[target] + '?')) return;
      const all = box.querySelectorAll('button'); all.forEach(x => x.disabled = true); notice('Đang xử lý…');
      try {
        await requestJson(main.dataset.api, main.dataset.csrf, {action: 'transition', shipmentId: positiveId(form.dataset.id), target, reason: form.elements.reason.value.trim()});
        sessionStorage.setItem('shipment-done', 'Đã cập nhật: ' + SHIPMENT_LABELS[target] + '.'); location.reload();
      } catch (e) { notice(e.message, 'error'); all.forEach(x => x.disabled = false); }
    });
    box.append(b);
  });
})();
