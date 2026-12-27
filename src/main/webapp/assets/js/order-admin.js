'use strict';

// UI hints only: the existing services remain authoritative about transitions and roles.
const ORDER_LABELS = Object.freeze({
  PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', PROCESSING: 'Đang chuẩn bị',
  SHIPPED: 'Đã gửi hàng', DELIVERED: 'Đã giao hàng', CANCELLED: 'Đã hủy'
});
const SHIPMENT_LABELS = Object.freeze({
  PENDING: 'Chờ gửi hàng', SHIPPED: 'Đã xuất kho', IN_TRANSIT: 'Đang vận chuyển',
  DELIVERED: 'Đã giao hàng', FAILED: 'Giao thất bại', CANCELLED: 'Đã hủy'
});
const PAYMENT_LABELS = Object.freeze({
  PENDING: 'Chưa thu tiền', PAID: 'Đã thu tiền', FAILED: 'Thất bại',
  CANCELLED: 'Đã hủy', REFUNDED: 'Đã hoàn tiền'
});
const ORDER_ACTION = Object.freeze({CONFIRMED: 'Xác nhận đơn', PROCESSING: 'Bắt đầu chuẩn bị', CANCELLED: 'Hủy đơn'});
const SHIPMENT_ACTION = Object.freeze({SHIPPED: 'Xuất kho / gửi hàng', IN_TRANSIT: 'Đang vận chuyển / giao lại',
  DELIVERED: 'Xác nhận đã giao', FAILED: 'Giao thất bại'});

function orderTargets(detail) {
  const {order, shipment, payment} = detail;
  const targets = order.status === 'PENDING' ? ['CONFIRMED']
    : order.status === 'CONFIRMED' ? ['PROCESSING'] : [];
  if (['PENDING','CONFIRMED','PROCESSING'].includes(order.status)
      && (!shipment || ['PENDING','CANCELLED'].includes(shipment.status))
      && (!payment || ['PENDING','CANCELLED'].includes(payment.status))) targets.push('CANCELLED');
  return targets;
}
function shipmentTargets(status) {
  return ({
    PENDING: ['SHIPPED'], SHIPPED: ['IN_TRANSIT','DELIVERED','FAILED'],
    IN_TRANSIT: ['DELIVERED','FAILED'], FAILED: ['IN_TRANSIT']
  })[status] || [];
}
function positiveId(value) {
  const raw = String(value);
  const number = Number(raw);
  if (!/^\d+$/.test(raw) || !Number.isSafeInteger(number) || number <= 0) {
    throw new Error('ID phải là số nguyên dương trong phạm vi hỗ trợ.');
  }
  return number;
}
async function requestJson(url, csrf, body, fetcher = fetch) {
  const options = {credentials: 'same-origin', cache: 'no-store', headers: {Accept: 'application/json'}};
  if (body !== undefined) {
    options.method = 'POST';
    options.headers['Content-Type'] = 'application/json';
    options.headers['X-CSRF-Token'] = csrf;
    options.body = JSON.stringify(body);
  }
  const response = await fetcher(url, options);
  const data = await response.json().catch(() => null);
  if (!response.ok || data === null) {
    const message = response.status === 401 ? 'Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.'
      : response.status === 403 ? 'Không có quyền thực hiện hoặc phiên CSRF không còn hợp lệ.'
      : response.status === 409 ? 'Trạng thái đã thay đổi hoặc thao tác không hợp lệ. Hãy tải lại.'
      : response.status === 404 ? 'Không tìm thấy dữ liệu.'
      : response.status >= 500 ? 'Lỗi máy chủ; chưa thể xác nhận kết quả. Hãy tải lại trước khi thử tiếp.'
      : (data && typeof data.error === 'string' ? data.error : 'Không thể đọc phản hồi từ máy chủ.');
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }
  return data;
}
// Câu gợi ý cho nhân viên biết bước kế tiếp nằm ở đâu.
function nextHint({order, shipment, payment}) {
  if (order.status === 'PENDING') return payment && payment.method === 'VNPAY' && payment.status !== 'PAID'
    ? 'Đơn VNPay chưa thanh toán nên chưa xác nhận được.' : 'Kiểm tra hàng và địa chỉ rồi xác nhận đơn.';
  if (order.status === 'CONFIRMED') return 'Bắt đầu chuẩn bị khi kho đã sẵn sàng soạn hàng.';
  if (order.status === 'PROCESSING') return shipment ? 'Xuất kho ở khung Vận chuyển khi đã giao hàng cho đơn vị vận chuyển.' : 'Tạo vận đơn ở khung Vận chuyển.';
  if (order.status === 'SHIPPED') return shipment && shipment.status === 'FAILED'
    ? 'Giao thất bại. Liên hệ khách rồi giao lại ở khung Vận chuyển.' : 'Cập nhật kết quả giao hàng ở khung Vận chuyển.';
  if (order.status === 'DELIVERED') return canCollect({order, payment}) ? 'Đã giao xong. Còn ghi nhận tiền COD ở khung Thanh toán.' : 'Đơn đã hoàn tất.';
  return 'Đơn đã hủy.';
}
function canCollect(detail) {
  return detail.order.status === 'DELIVERED' && detail.payment
    && detail.payment.method === 'COD' && detail.payment.status === 'PENDING'
    && Number(detail.payment.amount) === Number(detail.order.total);
}
function initAdmin(root) {
  const config = root.dataset;
  const labels = ORDER_LABELS;
  const listApi = config.orders;
  const el = id => document.getElementById(id);
  const $detail = el('record-detail');
  const $list = el('order-list');
  const $status = el('status-filter');
  const $search = el('text-filter');
  const $notice = el('operation-message');
  // Mã đơn chứa UUID dài, danh sách chỉ cần phần đầu. Mã đầy đủ có trong chi tiết và khi rê chuột.
  const shortCode = value => String(value).length > 13 ? String(value).slice(0, 12) + '…' : String(value);
  const PAGE_SIZE = 20;
  let page = 1, total = 0, listRequest = 0, typing;
  let rows = [], currentId = null, busy = false, listLoaded = false;
  const api = (url, body) => requestJson(url, config.csrf, body);
  const fmtMoney = value => value == null ? '—' : new Intl.NumberFormat('vi-VN', {
    maximumFractionDigits: 2
  }).format(value) + ' ₫';
  const fmtDate = value => {
    if (value == null) return '—';
    // Jackson JavaTimeModule can emit epoch seconds or ISO-8601.
    const date = new Date(typeof value === 'number' ? value * 1000 : value);
    return Number.isNaN(date.getTime()) ? String(value)
      : date.toLocaleString('en-GB', {timeZone: 'Asia/Ho_Chi_Minh', day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit'}).replace(',', '');
  };
  // All server-controlled strings are inserted via textContent, never innerHTML.
  const node = (tag, text, cls) => {
    const item = document.createElement(tag);
    if (text !== undefined && text !== null) item.textContent = String(text);
    if (cls) item.className = cls;
    return item;
  };
  const link = (url, text, cls = 'secondary') => {
    const a = node('a', text, cls); a.href = url; return a;
  };
  const scopedUrl = (route, key, value) => route + '?' + new URLSearchParams({[key]: String(value)});
  const badge = (state, map) => {
    const b = node('span', map[state] || state || '—', 'order-badge'); b.dataset.state = state || ''; return b;
  };
  const btn = (text, handler, cls = 'secondary') => {
    const b = node('button', text, cls); b.type = 'button'; b.addEventListener('click', handler); return b;
  };
  function notice(text, type = '') {
    $notice.hidden = !text;
    $notice.className = 'message' + (type ? ' ' + type : '');
    $notice.replaceChildren(node('span', text || ''));
  }
  function errorNotice(error, mutation) {
    let message = error.message || 'Không thể kết nối máy chủ.';
    if (mutation && (!error.status || error.status >= 500)) {
      message = message.replace(/\.?$/, '.') + ' Kết quả thao tác có thể chưa rõ; làm mới dữ liệu trước khi gửi lại.';
    }
    notice(message, 'error');
    $notice.scrollIntoView({block:'nearest'});
    if (error.status === 401 || error.status === 403) {
      $notice.append(' ', link(config.login, 'Đăng nhập lại', 'inline-link'));
    }
  }
  async function run(action, {mutation = false} = {}) {
    if (busy) return;
    busy = true;
    const enabled = Array.from(root.querySelectorAll('button,input,select,textarea')).filter(x => !x.disabled);
    enabled.forEach(x => x.disabled = true);
    root.setAttribute('aria-busy', 'true');
    notice('Đang xử lý…');
    try { await action(); }
    catch (err) { errorNotice(err, mutation); }
    finally {
      busy = false;
      enabled.forEach(x => x.disabled = false);
      updatePager();
      root.removeAttribute('aria-busy');
    }
  }
  function makeTable(headers, values) {
    const wrap = node('div', null, 'scroll-table');
    const table = node('table', null, 'account-table order-table stack-table');
    const hr = node('tr');
    headers.forEach(label => hr.append(node('th', label)));
    const head = node('thead'); head.append(hr); table.append(head);
    const body = node('tbody');
    values.forEach(cells => {
      const row = node('tr');
      cells.forEach((value, i) => {
        const cell = node('td'); if (headers[i]) cell.dataset.label = headers[i];
        if (value instanceof Node) cell.append(value); else cell.textContent = value == null ? '—' : String(value);
        row.append(cell);
      });
      body.append(row);
    });
    table.append(body); wrap.append(table); return wrap;
  }
  function info(pairs, cls = 'order-info') {
    const dl = node('dl', null, cls);
    pairs.forEach(([name,value]) => {
      dl.append(node('dt', name));
      const dd = node('dd'); if (value instanceof Node) dd.append(value); else dd.textContent = value == null ? '—' : String(value);
      dl.append(dd);
    });
    return dl;
  }
  function panel(title) {
    const p = node('section', null, 'order-panel'); p.append(node('h2', title)); return p;
  }
  function renderList() {
    const headers = ['Đơn hàng', 'Người nhận', 'Tổng tiền', 'Trạng thái', 'Ngày đặt', ''];
    const head = node('tr'); headers.forEach(h => head.append(node('th', h))); el('list-head').replaceChildren(head);
    const body = el('list-body'); body.replaceChildren();
    rows.forEach(row => {
      const code = node('div');
      const number = node('strong', '#' + row.id, 'order-code'); number.title = row.orderNumber;
      code.append(number, node('small', shortCode(row.orderNumber), 'order-subtle order-block'));
      const cells = [code, row.recipientName, fmtMoney(row.total), badge(row.status, labels), fmtDate(row.createdAt)];
      cells.push(btn('Chi tiết', () => run(async () => { await openRecord(row.id); notice(''); })));
      const tr = node('tr');
      cells.forEach((value, i) => { const td = node('td'); if (headers[i]) td.dataset.label = headers[i]; if (value instanceof Node) td.append(value); else td.textContent = value ?? '—'; tr.append(td); });
      body.append(tr);
    });
    if (!rows.length) {
      const tr = node('tr'); const td = node('td', 'Không có dữ liệu phù hợp.', 'order-subtle'); td.colSpan = headers.length; tr.append(td); body.append(tr);
    }
    el('list-summary').textContent = listLoaded ? total + ' đơn' : 'Chưa tải được danh sách.';
    updatePager();
  }
  const pages = () => Math.max(1, Math.ceil(total / PAGE_SIZE));
  function updatePager() {
    el('list-pager').hidden = !listLoaded || pages() === 1;
    el('list-page').textContent = 'Trang ' + page + ' / ' + pages();
    el('list-prev').disabled = page <= 1; el('list-next').disabled = page >= pages();
  }
  // Máy chủ lọc và phân trang. Gõ nhanh tạo nhiều yêu cầu, chỉ nhận kết quả của yêu cầu mới nhất.
  async function loadList() {
    const mine = ++listRequest;
    const [kind, value] = $status.value.split(':');
    const params = new URLSearchParams({page: String(page), q: $search.value.trim()});
    if (value) params.set(kind, value); else if (kind) params.set('status', kind);
    const data = await api(listApi + '?' + params);
    if (mine !== listRequest) return;
    if (!data || !Array.isArray(data.rows)) throw new Error('Định dạng danh sách không hợp lệ.');
    rows = data.rows; total = data.total; page = data.page; listLoaded = true; renderList();
  }
  function filterList() {
    page = 1; loadList().then(() => notice('')).catch(error => errorNotice(error));
  }
  function clearDetail() {
    currentId = null;
    $detail.hidden = true; $list.hidden = false;
    $detail.replaceChildren();
  }
  async function openRecord(value) {
    const id = positiveId(value);
    clearDetail();
    const data = await api(scopedUrl(listApi, 'id', id));
    if (!data || (!data.order)) throw new Error('Định dạng chi tiết không hợp lệ.');
    currentId = id;
    renderOrder(data);
    $detail.hidden = false; $list.hidden = true;
    window.history.replaceState(null, '', '?id=' + id);
    $detail.focus({preventScroll:true});
    window.scrollTo(0,0);
  }
  async function afterWrite(url, body, label, selectId) {
    // Never infer success from a click. Only the API response confirms the mutation.
    let result;
    try { result = await api(url, body); }
    catch (error) {
      // A failed/unknown request may have raced with another staff or committed before disconnect.
      clearDetail(); listLoaded = false; rows = []; renderList();
      throw error;
    }
    const id = selectId ?? (result.orderId ?? result.id);
    clearDetail();
    try {
      await loadList();
      if (id != null) await openRecord(id);
      notice(label, 'success');
    } catch (_) {
      notice(label + ' API đã xác nhận thành công. Chưa tải lại được dữ liệu; dùng Làm mới hoặc tra cứu ID.', 'success');
      clearDetail();
    }
  }
  function transitionForm(parent, targets, names, submit) {
    if (!targets.length) { parent.append(node('p','Không còn thao tác nào ở bước này.','order-subtle')); return; }
    const form = node('form', null, 'order-command');
    const label = node('label', 'Ghi chú (không bắt buộc)');
    const reason = node('textarea'); reason.maxLength = 500; reason.rows = 1; label.append(reason); form.append(label);
    const actions = node('div', null, 'order-actions');
    targets.forEach(target => {
      const text = names[target] || target;
      const b = btn(text, () => {
        if (busy) return;
        if (['CANCELLED','SHIPPED','DELIVERED'].includes(target) && !window.confirm(text + '?')) return;
        run(() => submit(target, reason.value.trim()), {mutation: true});
      }, target === 'CANCELLED' ? 'secondary danger' : '');
      actions.append(b);
    });
    form.append(actions); form.addEventListener('submit', e => e.preventDefault()); parent.append(form);
  }
  function shipmentCreateForm(orderId) {
    const form = node('form', null, 'order-command');
    const fields = [['Đơn vị vận chuyển','carrier',100], ['Mã vận đơn','trackingNumber',150]];
    fields.forEach(([label,name,max]) => {
      const l = node('label',label); const input = node('input'); input.name = name; input.required = true; input.maxLength = max; l.append(input); form.append(l);
    });
    const button = node('button','Tạo vận đơn'); button.type = 'submit'; form.append(button);
    form.addEventListener('submit', event => {
      event.preventDefault(); const data = new FormData(form);
      run(() => afterWrite(config.shipments, {action:'create', orderId:positiveId(orderId),
        carrier:String(data.get('carrier')).trim(), trackingNumber:String(data.get('trackingNumber')).trim()},
        'Đã tạo vận đơn.', orderId), {mutation:true});
    });
    return form;
  }
  function renderShipmentPanel(shipment, orderId) {
    const p = panel('Vận chuyển');
    if (!shipment) { p.append(node('p', 'Chưa có vận đơn.', 'order-subtle')); return p; }
    p.append(info([['ID vận đơn','#'+shipment.id], ['ID đơn hàng','#'+shipment.orderId],
      ['Đơn vị vận chuyển',shipment.carrier], ['Mã vận đơn',shipment.trackingNumber],
      ['Trạng thái',badge(shipment.status, SHIPMENT_LABELS)], ['Ngày gửi',fmtDate(shipment.shippedAt)],
      ['Ngày giao',fmtDate(shipment.deliveredAt)]]));
    transitionForm(p, shipmentTargets(shipment.status), SHIPMENT_ACTION, (target,reason) =>
      afterWrite(config.shipments,{action:'transition',shipmentId:positiveId(shipment.id),target,reason},
        'Đã cập nhật vận đơn.', orderId));
    return p;
  }
  function orderSteps(status) {
    if (status === 'CANCELLED') return badge(status, ORDER_LABELS);
    const flow = ['PENDING','CONFIRMED','PROCESSING','SHIPPED','DELIVERED'], at = flow.indexOf(status);
    const list = node('ol', null, 'order-steps');
    flow.forEach((key, i) => { const li = node('li', ORDER_LABELS[key], i <= at ? 'done' : ''); if (i === at) li.setAttribute('aria-current','step'); list.append(li); });
    return list;
  }
  function renderOrder(detail) {
    const o = detail.order, s = detail.shipment, p = detail.payment;
    const header = panel('Đơn #' + o.id);
    header.append(node('p',o.orderNumber,'order-subtle'),orderSteps(o.status),
      info([['Khách hàng','#'+o.customerId],['Ngày đặt',fmtDate(o.createdAt)],['Cập nhật',fmtDate(o.updatedAt)]]));
    header.append(node('p', nextHint(detail), 'order-hint'));
    if (orderTargets(detail).length) transitionForm(header, orderTargets(detail), ORDER_ACTION, (target,reason) =>
      afterWrite(config.orders,{orderId:positiveId(o.id),target,reason},'Đã cập nhật đơn hàng.',o.id));
    const items = panel('Sản phẩm');
    items.append(makeTable(['Sản phẩm','SKU / màu / cỡ','SL','Đơn giá','Thành tiền'],
      (detail.items || []).map(i => [i.productName,[i.sku,i.color,i.size].filter(Boolean).join(' · '),
        i.quantity,fmtMoney(i.unitPrice),fmtMoney(i.lineTotal)])),
      info([['Tạm tính',fmtMoney(o.subtotal)],['Giảm giá',fmtMoney(o.discount)],['Phí giao hàng',fmtMoney(o.shippingFee)],['Tổng đơn',fmtMoney(o.total)]],'order-money'));
    const contact = panel('Thông tin người nhận');
    contact.append(info([['Họ tên',o.recipientName],['Số điện thoại',o.recipientPhone],['Địa chỉ',o.shippingAddress]]));
    const payment = panel('Thanh toán');
    if (p) {
      payment.append(info([['Phương thức',p.method],['Trạng thái',badge(p.status,PAYMENT_LABELS)],['Số tiền',fmtMoney(p.amount)],
        ['Mã thanh toán',p.transactionReference],['Thời điểm thu',fmtDate(p.collectedAt)]]));
      if (canCollect(detail)) payment.append(link(scopedUrl(config.payment,'orderId',o.id),'Xác minh và ghi nhận thu COD','button-link'));
      else if (p.method === 'COD' && p.status === 'PENDING') payment.append(node('p','Ghi nhận tiền COD sau khi giao hàng xong.','order-subtle'));
    } else payment.append(node('p','Chưa có thông tin thanh toán.','order-subtle'));
    const shipment = renderShipmentPanel(s,o.id);
    if (!s && o.status === 'PROCESSING') shipment.append(shipmentCreateForm(o.id));
    const history = panel('Lịch sử trạng thái đơn');
    const events = detail.history || [];
    if (!events.length) history.append(node('p','Chưa có lịch sử.','order-subtle'));
    else history.append(makeTable(['Thời điểm','Từ','Đến','Nhân viên','Ghi chú'],events.map(h =>
      [fmtDate(h.changedAt),h.fromStatus ? ORDER_LABELS[h.fromStatus] || h.fromStatus : '—',
        badge(h.toStatus,ORDER_LABELS),h.changedByStaffId == null ? 'Hệ thống' : '#'+h.changedByStaffId,h.reason])));
    const grid = node('div',null,'order-detail-grid');
    const left = node('div',null,'order-stack'); left.append(header,items,history);
    // Khung có việc cần làm được đưa lên đầu để không phải cuộn trang.
    const shipFirst = ['PROCESSING','SHIPPED'].includes(o.status); if (shipFirst) shipment.classList.add('next-panel');
    const right = node('aside',null,'order-stack'); right.append(...(shipFirst ? [shipment,contact,payment] : [contact,payment,shipment]));
    grid.append(left,right);
    const back = node('div',null,'back-row');
    back.append(btn('← Danh sách đơn', () => { clearDetail(); window.history.replaceState(null, '', location.pathname); $search.focus({preventScroll:true}); window.scrollTo(0,0); }));
    $detail.replaceChildren(back,grid);
  }
  Object.entries(labels).forEach(([key, text]) => { const opt = node('option', text); opt.value = key; $status.append(opt); });
  $status.append(new Option('Đang chuẩn bị, chưa có vận đơn', 'todo:NO_SHIPMENT'), new Option('Đã giao, chưa thu COD', 'todo:COD_UNPAID'));
  const query = new URLSearchParams(window.location.search);
  const wanted = query.get('todo') ? 'todo:' + query.get('todo') : query.get('status');
  if ([...$status.options].some(option => option.value === wanted)) $status.value = wanted;
  $status.addEventListener('change', filterList);
  $search.addEventListener('input', () => { clearTimeout(typing); typing = setTimeout(filterList, 300); });
  const turn = step => run(async () => { page += step; await loadList(); notice(''); });
  el('list-prev').addEventListener('click', () => turn(-1)); el('list-next').addEventListener('click', () => turn(1));
  el('refresh-orders').addEventListener('click', () => run(async () => {
    const id = currentId;
    await loadList(); if (id != null) await openRecord(id); notice('');
  }));
  el('id-lookup').addEventListener('submit', event => {
    event.preventDefault(); const id = new FormData(event.currentTarget).get('id');
    run(async () => { await openRecord(id); notice(''); });
  });
  run(async () => {
    await loadList();
    const id = new URLSearchParams(window.location.search).get('id');
    if (id) await openRecord(id);
    notice('');
  });
}
if (typeof document !== 'undefined') {
  const root = document.getElementById('order-admin'); if (root) initAdmin(root);
}
if (typeof module !== 'undefined' && module.exports) {
  module.exports = {orderTargets,shipmentTargets,positiveId,requestJson,canCollect,nextHint};
}
