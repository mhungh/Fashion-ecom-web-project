// Bật chế độ nghiêm ngặt của JavaScript.
'use strict';

// Đây chỉ là gợi ý cho giao diện. Service ở máy chủ mới quyết định bước chuyển và quyền.
// Bảng dịch trạng thái đơn sang tiếng Việt. Object.freeze không cho sửa.
const ORDER_LABELS = Object.freeze({
  PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', PROCESSING: 'Đang chuẩn bị',
  SHIPPED: 'Đã gửi hàng', DELIVERED: 'Đã giao hàng', CANCELLED: 'Đã hủy'
});
// Nhãn tiếng Việt của trạng thái vận đơn.
const SHIPMENT_LABELS = Object.freeze({
  PENDING: 'Chờ gửi hàng', SHIPPED: 'Đã xuất kho', IN_TRANSIT: 'Đang vận chuyển',
  DELIVERED: 'Đã giao hàng', FAILED: 'Giao thất bại', CANCELLED: 'Đã hủy'
});
// Nhãn tiếng Việt của trạng thái thanh toán.
const PAYMENT_LABELS = Object.freeze({
  PENDING: 'Chưa thu tiền', PAID: 'Đã thu tiền', FAILED: 'Thất bại',
  CANCELLED: 'Đã hủy', REFUNDED: 'Đã hoàn tiền'
});
// Chữ trên nút đổi trạng thái đơn.
const ORDER_ACTION = Object.freeze({CONFIRMED: 'Xác nhận đơn', PROCESSING: 'Bắt đầu chuẩn bị', CANCELLED: 'Hủy đơn'});
// Chữ trên nút đổi trạng thái vận đơn.
const SHIPMENT_ACTION = Object.freeze({SHIPPED: 'Xuất kho / gửi hàng', IN_TRANSIT: 'Đang vận chuyển / giao lại',
  DELIVERED: 'Xác nhận đã giao', FAILED: 'Giao thất bại'});

// Tính các nút được hiện cho một đơn. Chỉ để gợi ý, máy chủ vẫn kiểm tra lại.
function orderTargets(detail) {
  // Tách đơn, vận đơn, thanh toán từ dữ liệu chi tiết.
  const {order, shipment, payment} = detail;
  // PENDING thì xác nhận, CONFIRMED thì chuẩn bị, còn lại không có bước tiến.
  const targets = order.status === 'PENDING' ? ['CONFIRMED']
    : order.status === 'CONFIRMED' ? ['PROCESSING'] : [];
  // Đơn VNPay chưa trả tiền thì không cho tiến tiếp.
  if (payment?.method === 'VNPAY' && payment.status !== 'PAID') targets.length = 0;
  // Được hủy khi chưa xuất kho. Đơn VNPay đã trả thì hủy xong sẽ chờ hoàn tiền.
  if (['PENDING','CONFIRMED','PROCESSING'].includes(order.status)
      && (!shipment || ['PENDING','CANCELLED'].includes(shipment.status))
      && (!payment || ['PENDING','CANCELLED'].includes(payment.status)
          || (payment.method === 'VNPAY' && payment.status === 'PAID'))) targets.push('CANCELLED');
  // Trả danh sách trạng thái đích.
  return targets;
}
// Các bước hợp lệ tiếp theo của vận đơn.
function shipmentTargets(status) {
  return ({
    PENDING: ['SHIPPED'], SHIPPED: ['IN_TRANSIT','DELIVERED','FAILED'],
    IN_TRANSIT: ['DELIVERED','FAILED'], FAILED: ['IN_TRANSIT']
  })[status] || [];
}
// Kiểm tra ID là số nguyên dương trước khi gửi.
function positiveId(value) {
  const raw = String(value);
  const number = Number(raw);
  // Chỉ chấp nhận chuỗi toàn chữ số và nằm trong giới hạn số an toàn.
  if (!/^\d+$/.test(raw) || !Number.isSafeInteger(number) || number <= 0) {
    throw new Error('ID phải là số nguyên dương trong phạm vi hỗ trợ.');
  }
  // Trả về dạng số.
  return number;
}
// Hàm gọi API dùng chung. Có body thì POST, không có thì GET.
async function requestJson(url, csrf, body, fetcher = fetch) {
  // Gửi cookie phiên cùng nguồn, không dùng cache, yêu cầu trả JSON.
  const options = {credentials: 'same-origin', cache: 'no-store', headers: {Accept: 'application/json'}};
  // Chỉ thêm các phần của POST khi có dữ liệu gửi lên.
  if (body !== undefined) {
    options.method = 'POST';
    options.headers['Content-Type'] = 'application/json';
    // Mã CSRF trong header để máy chủ biết yêu cầu đến từ trang của mình.
    options.headers['X-CSRF-Token'] = csrf;
    options.body = JSON.stringify(body);
  }
  // Gửi yêu cầu và chờ phản hồi.
  const response = await fetcher(url, options);
  // Đọc JSON, đọc không được thì coi là null.
  const data = await response.json().catch(() => null);
  // HTTP báo lỗi hoặc không đọc được JSON.
  if (!response.ok || data === null) {
    // Đổi mã HTTP thành câu tiếng Việt dễ hiểu.
    const message = response.status === 401 ? 'Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại.'
      : response.status === 403 ? 'Không có quyền thực hiện hoặc phiên CSRF không còn hợp lệ.'
      : response.status === 409 ? 'Trạng thái đã thay đổi hoặc thao tác không hợp lệ. Hãy tải lại.'
      : response.status === 404 ? 'Không tìm thấy dữ liệu.'
      : response.status >= 500 ? 'Lỗi máy chủ; chưa thể xác nhận kết quả. Hãy tải lại trước khi thử tiếp.'
      : (data && typeof data.error === 'string' ? data.error : 'Không thể đọc phản hồi từ máy chủ.');
    // Ném lỗi kèm mã để nơi gọi xử lý.
    const error = new Error(message);
    error.status = response.status;
    throw error;
  }
  // Thành công thì trả dữ liệu.
  return data;
}
// Câu gợi ý cho nhân viên biết bước kế tiếp nằm ở đâu.
// Chọn câu gợi ý theo trạng thái đơn.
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
// Được ghi nhận COD khi: đơn đã giao, trả bằng COD, chưa thu, số tiền khớp.
function canCollect(detail) {
  return detail.order.status === 'DELIVERED' && detail.payment
    && detail.payment.method === 'COD' && detail.payment.status === 'PENDING'
    && Number(detail.payment.amount) === Number(detail.order.total);
}
// Khởi tạo trang đơn hàng.
function initAdmin(root) {
  // Đọc cấu hình từ các thuộc tính data- trong JSP.
  const config = root.dataset;
  const labels = ORDER_LABELS;
  const listApi = config.orders;
  // el: tìm phần tử theo id.
  const el = id => document.getElementById(id);
  // Các phần tử chính của trang: chi tiết, danh sách, ô lọc, ô tìm, thông báo.
  const $detail = el('record-detail');
  const $list = el('order-list');
  const $status = el('status-filter');
  const $search = el('text-filter');
  const $notice = el('operation-message');
  // Mã đơn chứa UUID dài, danh sách chỉ cần phần đầu. Mã đầy đủ có trong chi tiết và khi rê chuột.
  const shortCode = value => String(value).length > 13 ? String(value).slice(0, 12) + '…' : String(value);
  // Số đơn mỗi trang.
  const PAGE_SIZE = 20;
  // page: trang hiện tại. listRequest: số thứ tự lần tải. typing: hẹn giờ khi đang gõ.
  let page = 1, total = 0, listRequest = 0, typing;
  // rows: dữ liệu đang hiện. busy: đang có thao tác chạy.
  let rows = [], currentId = null, busy = false, listLoaded = false;
  // api: gọi requestJson kèm mã CSRF của trang.
  const api = (url, body) => requestJson(url, config.csrf, body);
  // Định dạng tiền kiểu Việt Nam.
  const fmtMoney = value => value == null ? '—' : new Intl.NumberFormat('vi-VN', {
    maximumFractionDigits: 2
  }).format(value) + ' ₫';
  // Định dạng ngày giờ theo múi giờ Việt Nam.
  const fmtDate = value => {
    if (value == null) return '—';
    // Jackson JavaTimeModule can emit epoch seconds or ISO-8601.
    const date = new Date(typeof value === 'number' ? value * 1000 : value);
    return Number.isNaN(date.getTime()) ? String(value)
      : date.toLocaleString('en-GB', {timeZone: 'Asia/Ho_Chi_Minh', day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit'}).replace(',', '');
  };
  // Mọi chuỗi từ máy chủ được gắn bằng textContent, không dùng innerHTML.
  // node: tạo phần tử kèm chữ và class. textContent chống chèn mã.
  const node = (tag, text, cls) => {
    const item = document.createElement(tag);
    if (text !== undefined && text !== null) item.textContent = String(text);
    if (cls) item.className = cls;
    return item;
  };
  // link: tạo liên kết.
  const link = (url, text, cls = 'secondary') => {
    const a = node('a', text, cls); a.href = url; return a;
  };
  // Ghép địa chỉ có một tham số, tự mã hóa ký tự đặc biệt.
  const scopedUrl = (route, key, value) => route + '?' + new URLSearchParams({[key]: String(value)});
  // badge: nhãn trạng thái có màu.
  const badge = (state, map) => {
    const b = node('span', map[state] || state || '—', 'order-badge'); b.dataset.state = state || ''; return b;
  };
  // btn: tạo nút và gắn hàm xử lý.
  const btn = (text, handler, cls = 'secondary') => {
    const b = node('button', text, cls); b.type = 'button'; b.addEventListener('click', handler); return b;
  };
  // Hiện hoặc ẩn thông báo chung.
  function notice(text, type = '') {
    $notice.hidden = !text;
    $notice.className = 'message' + (type ? ' ' + type : '');
    $notice.replaceChildren(node('span', text || ''));
  }
  // Hiện lỗi. mutation=true nghĩa là thao tác ghi.
  function errorNotice(error, mutation) {
    let message = error.message || 'Không thể kết nối máy chủ.';
    // Lỗi mạng hoặc lỗi máy chủ khi ghi: chưa biết đã lưu hay chưa, nhắc tải lại.
    if (mutation && (!error.status || error.status >= 500)) {
      message = message.replace(/\.?$/, '.') + ' Kết quả thao tác có thể chưa rõ; làm mới dữ liệu trước khi gửi lại.';
    }
    notice(message, 'error');
    $notice.scrollIntoView({block:'nearest'});
    // Hết phiên hoặc không đủ quyền thì gắn liên kết đăng nhập lại.
    if (error.status === 401 || error.status === 403) {
      $notice.append(' ', link(config.login, 'Đăng nhập lại', 'inline-link'));
    }
  }
  // Chạy một thao tác và chặn bấm chồng.
  async function run(action, {mutation = false} = {}) {
    if (busy) return;
    busy = true;
    // Khóa mọi nút và ô nhập đang mở.
    const enabled = Array.from(root.querySelectorAll('button,input,select,textarea')).filter(x => !x.disabled);
    enabled.forEach(x => x.disabled = true);
    root.setAttribute('aria-busy', 'true');
    notice('Đang xử lý…');
    // Chạy thao tác, lỗi thì hiện thông báo.
    try { await action(); }
    catch (err) { errorNotice(err, mutation); }
    // Dù thành công hay lỗi cũng mở khóa lại.
    finally {
      busy = false;
      enabled.forEach(x => x.disabled = false);
      updatePager();
      root.removeAttribute('aria-busy');
    }
  }
  // Dựng bảng từ danh sách tiêu đề và các dòng.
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
        // data-label để trên điện thoại mỗi ô tự hiện tên cột.
        const cell = node('td'); if (headers[i]) cell.dataset.label = headers[i];
        if (value instanceof Node) cell.append(value); else cell.textContent = value == null ? '—' : String(value);
        row.append(cell);
      });
      body.append(row);
    });
    table.append(body); wrap.append(table); return wrap;
  }
  // Dựng danh sách 'tên: giá trị'.
  function info(pairs, cls = 'order-info') {
    const dl = node('dl', null, cls);
    pairs.forEach(([name,value]) => {
      dl.append(node('dt', name));
      const dd = node('dd'); if (value instanceof Node) dd.append(value); else dd.textContent = value == null ? '—' : String(value);
      dl.append(dd);
    });
    return dl;
  }
  // Tạo một khung có tiêu đề.
  function panel(title) {
    const p = node('section', null, 'order-panel'); p.append(node('h2', title)); return p;
  }
  // Vẽ lại bảng danh sách đơn từ biến rows.
  function renderList() {
    const headers = ['Đơn hàng', 'Người nhận', 'Tổng tiền', 'Trạng thái', 'Ngày đặt', ''];
    const head = node('tr'); headers.forEach(h => head.append(node('th', h))); el('list-head').replaceChildren(head);
    const body = el('list-body'); body.replaceChildren();
    rows.forEach(row => {
      // Cột đầu: số đơn và mã rút gọn.
      const code = node('div');
      const number = node('strong', '#' + row.id, 'order-code'); number.title = row.orderNumber;
      code.append(number, node('small', shortCode(row.orderNumber), 'order-subtle order-block'));
      // Các ô còn lại của dòng.
      const cells = [code, row.recipientName, fmtMoney(row.total), badge(row.status, labels), fmtDate(row.createdAt)];
      // Nút mở chi tiết.
      cells.push(btn('Chi tiết', () => run(async () => { await openRecord(row.id); notice(''); })));
      const tr = node('tr');
      cells.forEach((value, i) => { const td = node('td'); if (headers[i]) td.dataset.label = headers[i]; if (value instanceof Node) td.append(value); else td.textContent = value ?? '—'; tr.append(td); });
      body.append(tr);
    });
    // Không có đơn nào thì hiện một dòng báo.
    if (!rows.length) {
      const tr = node('tr'); const td = node('td', 'Không có dữ liệu phù hợp.', 'order-subtle'); td.colSpan = headers.length; tr.append(td); body.append(tr);
    }
    // Cập nhật tổng số đơn.
    el('list-summary').textContent = listLoaded ? total + ' đơn' : 'Chưa tải được danh sách.';
    updatePager();
  }
  // Số trang, ít nhất là 1.
  const pages = () => Math.max(1, Math.ceil(total / PAGE_SIZE));
  // Bật tắt nút Trước, Sau.
  function updatePager() {
    el('list-pager').hidden = !listLoaded || pages() === 1;
    el('list-page').textContent = 'Trang ' + page + ' / ' + pages();
    el('list-prev').disabled = page <= 1; el('list-next').disabled = page >= pages();
  }
  // Máy chủ lọc và phân trang. Gõ nhanh tạo nhiều yêu cầu, chỉ nhận kết quả của yêu cầu mới nhất.
  async function loadList() {
    // Đánh số cho lần tải này.
    const mine = ++listRequest;
    // Giá trị ô lọc dạng 'TRẠNG_THÁI' hoặc 'todo:VIỆC'.
    const [kind, value] = $status.value.split(':');
    // Tham số gửi lên: số trang và từ khóa.
    const params = new URLSearchParams({page: String(page), q: $search.value.trim()});
    if (value) params.set(kind, value); else if (kind) params.set('status', kind);
    // Gọi API lấy một trang đơn.
    const data = await api(listApi + '?' + params);
    // Đã có lần tải mới hơn thì bỏ kết quả cũ.
    if (mine !== listRequest) return;
    // Kiểm tra dữ liệu trả về đúng dạng.
    if (!data || !Array.isArray(data.rows)) throw new Error('Định dạng danh sách không hợp lệ.');
    // Lưu dữ liệu và vẽ lại.
    rows = data.rows; total = data.total; page = data.page; listLoaded = true; renderList();
  }
  // Đổi bộ lọc thì quay về trang 1.
  function filterList() {
    page = 1; loadList().then(() => notice('')).catch(error => errorNotice(error));
  }
  // Đóng chi tiết, quay lại danh sách.
  function clearDetail() {
    currentId = null;
    $detail.hidden = true; $list.hidden = false;
    $detail.replaceChildren();
  }
  // Mở chi tiết một đơn.
  async function openRecord(value) {
    const id = positiveId(value);
    clearDetail();
    // Gọi API lấy đơn theo id.
    const data = await api(scopedUrl(listApi, 'id', id));
    if (!data || (!data.order)) throw new Error('Định dạng chi tiết không hợp lệ.');
    currentId = id;
    // Vẽ chi tiết và ẩn danh sách.
    renderOrder(data);
    $detail.hidden = false; $list.hidden = true;
    // Ghi id lên thanh địa chỉ để tải lại vẫn ở đúng đơn.
    window.history.replaceState(null, '', '?id=' + id);
    $detail.focus({preventScroll:true});
    window.scrollTo(0,0);
  }
  // Thao tác ghi: gọi API rồi nạp lại dữ liệu mới.
  async function afterWrite(url, body, label, selectId) {
    // Bấm nút chưa phải là thành công. Chỉ phản hồi của API mới xác nhận đã ghi.
    let result;
    // Chỉ coi là thành công khi API trả lời thành công.
    try { result = await api(url, body); }
    catch (error) {
      // Yêu cầu lỗi có thể đã đụng nhân viên khác, hoặc đã lưu xong trước khi mất kết nối.
      // Ghi lỗi: xóa dữ liệu cũ trên màn hình vì có thể đã sai.
      clearDetail(); listLoaded = false; rows = []; renderList();
      throw error;
    }
    // Xác định đơn cần mở lại.
    const id = selectId ?? (result.orderId ?? result.id);
    clearDetail();
    try {
      await loadList();
      if (id != null) await openRecord(id);
      // Báo thành công.
      notice(label, 'success');
    // Đã ghi được nhưng tải lại thất bại.
    } catch (_) {
      notice(label + ' API đã xác nhận thành công. Chưa tải lại được dữ liệu; dùng Làm mới hoặc tra cứu ID.', 'success');
      clearDetail();
    }
  }
  // Tạo ô ghi chú và các nút chuyển trạng thái.
  function transitionForm(parent, targets, names, submit) {
    // Không còn bước nào thì chỉ hiện một câu.
    if (!targets.length) { parent.append(node('p','Không còn thao tác nào ở bước này.','order-subtle')); return; }
    const form = node('form', null, 'order-command');
    const label = node('label', 'Ghi chú (không bắt buộc)');
    const reason = node('textarea'); reason.maxLength = 500; reason.rows = 1; label.append(reason); form.append(label);
    const actions = node('div', null, 'order-actions');
    targets.forEach(target => {
      const text = names[target] || target;
      const b = btn(text, () => {
        if (busy) return;
        // Hủy, xuất kho, đã giao thì hỏi xác nhận trước.
        if (['CANCELLED','SHIPPED','DELIVERED'].includes(target) && !window.confirm(text + '?')) return;
        // Chạy thao tác và đánh dấu đây là thao tác ghi.
        run(() => submit(target, reason.value.trim()), {mutation: true});
      }, target === 'CANCELLED' ? 'secondary danger' : '');
      actions.append(b);
    });
    form.append(actions); form.addEventListener('submit', e => e.preventDefault()); parent.append(form);
  }
  // Form tạo vận đơn gồm đơn vị vận chuyển và mã vận đơn.
  function shipmentCreateForm(orderId) {
    const form = node('form', null, 'order-command');
    const fields = [['Đơn vị vận chuyển','carrier',100], ['Mã vận đơn','trackingNumber',150]];
    fields.forEach(([label,name,max]) => {
      const l = node('label',label); const input = node('input'); input.name = name; input.required = true; input.maxLength = max; l.append(input); form.append(l);
    });
    const button = node('button','Tạo vận đơn'); button.type = 'submit'; form.append(button);
    // Khi gửi form thì gọi API action=create.
    form.addEventListener('submit', event => {
      event.preventDefault(); const data = new FormData(form);
      run(() => afterWrite(config.shipments, {action:'create', orderId:positiveId(orderId),
        carrier:String(data.get('carrier')).trim(), trackingNumber:String(data.get('trackingNumber')).trim()},
        'Đã tạo vận đơn.', orderId), {mutation:true});
    });
    return form;
  }
  // Khung vận chuyển trong trang chi tiết đơn.
  function renderShipmentPanel(shipment, orderId) {
    const p = panel('Vận chuyển');
    if (!shipment) { p.append(node('p', 'Chưa có vận đơn.', 'order-subtle')); return p; }
    // Thông tin vận đơn hiện có.
    p.append(info([['ID vận đơn','#'+shipment.id], ['ID đơn hàng','#'+shipment.orderId],
      ['Đơn vị vận chuyển',shipment.carrier], ['Mã vận đơn',shipment.trackingNumber],
      ['Trạng thái',badge(shipment.status, SHIPMENT_LABELS)], ['Ngày gửi',fmtDate(shipment.shippedAt)],
      ['Ngày giao',fmtDate(shipment.deliveredAt)]]));
    // Nút chuyển trạng thái vận đơn.
    transitionForm(p, shipmentTargets(shipment.status), SHIPMENT_ACTION, (target,reason) =>
      afterWrite(config.shipments,{action:'transition',shipmentId:positiveId(shipment.id),target,reason},
        'Đã cập nhật vận đơn.', orderId));
    return p;
  }
  // Thanh tiến trình các bước của đơn.
  function orderSteps(status) {
    if (status === 'CANCELLED') return badge(status, ORDER_LABELS);
    const flow = ['PENDING','CONFIRMED','PROCESSING','SHIPPED','DELIVERED'], at = flow.indexOf(status);
    const list = node('ol', null, 'order-steps');
    flow.forEach((key, i) => { const li = node('li', ORDER_LABELS[key], i <= at ? 'done' : ''); if (i === at) li.setAttribute('aria-current','step'); list.append(li); });
    return list;
  }
  // Vẽ toàn bộ trang chi tiết.
  function renderOrder(detail) {
    const o = detail.order, s = detail.shipment, p = detail.payment;
    // Khung đầu: số đơn, tiến trình, khách, ngày, gợi ý và nút thao tác.
    const header = panel('Đơn #' + o.id);
    header.append(node('p',o.orderNumber,'order-subtle'),orderSteps(o.status),
      info([['Khách hàng','#'+o.customerId],['Ngày đặt',fmtDate(o.createdAt)],['Cập nhật',fmtDate(o.updatedAt)]]));
    header.append(node('p', nextHint(detail), 'order-hint'));
    if (orderTargets(detail).length) transitionForm(header, orderTargets(detail), ORDER_ACTION, (target,reason) =>
      afterWrite(config.orders,{orderId:positiveId(o.id),target,reason},'Đã cập nhật đơn hàng.',o.id));
    // Khung sản phẩm và các khoản tiền.
    const items = panel('Sản phẩm');
    items.append(makeTable(['Sản phẩm','SKU / màu / cỡ','SL','Đơn giá','Thành tiền'],
      (detail.items || []).map(i => [i.productName,[i.sku,i.color,i.size].filter(Boolean).join(' · '),
        i.quantity,fmtMoney(i.unitPrice),fmtMoney(i.lineTotal)])),
      info([['Tạm tính',fmtMoney(o.subtotal)],['Giảm giá',fmtMoney(o.discount)],['Phí giao hàng',fmtMoney(o.shippingFee)],['Tổng đơn',fmtMoney(o.total)]],'order-money'));
    // Khung người nhận.
    const contact = panel('Thông tin người nhận');
    contact.append(info([['Họ tên',o.recipientName],['Số điện thoại',o.recipientPhone],['Địa chỉ',o.shippingAddress]]));
    // Khung thanh toán.
    const payment = panel('Thanh toán');
    if (p) {
      payment.append(info([['Phương thức',p.method],['Trạng thái',badge(p.status,PAYMENT_LABELS)],['Số tiền',fmtMoney(p.amount)],
        ['Mã thanh toán',p.transactionReference],['Thời điểm thu',fmtDate(p.collectedAt)]]));
      // Đủ điều kiện thì hiện liên kết sang trang thu COD.
      if (canCollect(detail)) payment.append(link(scopedUrl(config.payment,'orderId',o.id),'Xác minh và ghi nhận thu COD','button-link'));
      else if (p.method === 'COD' && p.status === 'PENDING') payment.append(node('p','Ghi nhận tiền COD sau khi giao hàng xong.','order-subtle'));
    } else payment.append(node('p','Chưa có thông tin thanh toán.','order-subtle'));
    // Khung vận chuyển, đơn đang chuẩn bị mà chưa có vận đơn thì thêm form tạo.
    const shipment = renderShipmentPanel(s,o.id);
    if (!s && o.status === 'PROCESSING') shipment.append(shipmentCreateForm(o.id));
    // Khung lịch sử trạng thái: ai đổi, lúc nào, vì sao.
    const history = panel('Lịch sử trạng thái đơn');
    const events = detail.history || [];
    if (!events.length) history.append(node('p','Chưa có lịch sử.','order-subtle'));
    else history.append(makeTable(['Thời điểm','Từ','Đến','Nhân viên','Ghi chú'],events.map(h =>
      [fmtDate(h.changedAt),h.fromStatus ? ORDER_LABELS[h.fromStatus] || h.fromStatus : '—',
        badge(h.toStatus,ORDER_LABELS),h.changedByStaffId == null ? 'Hệ thống' : '#'+h.changedByStaffId,h.reason])));
    // Xếp khung thành hai cột.
    const grid = node('div',null,'order-detail-grid');
    const left = node('div',null,'order-stack'); left.append(header,items,history);
    // Khung có việc cần làm được đưa lên đầu để không phải cuộn trang.
    const shipFirst = ['PROCESSING','SHIPPED'].includes(o.status); if (shipFirst) shipment.classList.add('next-panel');
    const right = node('aside',null,'order-stack'); right.append(...(shipFirst ? [shipment,contact,payment] : [contact,payment,shipment]));
    grid.append(left,right);
    // Nút quay lại danh sách.
    const back = node('div',null,'back-row');
    back.append(btn('← Danh sách đơn', () => { clearDetail(); window.history.replaceState(null, '', location.pathname); $search.focus({preventScroll:true}); window.scrollTo(0,0); }));
    $detail.replaceChildren(back,grid);
  }
  // Thêm các lựa chọn vào ô lọc trạng thái.
  Object.entries(labels).forEach(([key, text]) => { const opt = node('option', text); opt.value = key; $status.append(opt); });
  $status.append(new Option('Đang chuẩn bị, chưa có vận đơn', 'todo:NO_SHIPMENT'), new Option('Đã giao, chưa thu COD', 'todo:COD_UNPAID'));
  // Đọc bộ lọc từ URL, ví dụ bấm từ trang Tổng quan.
  const query = new URLSearchParams(window.location.search);
  const wanted = query.get('todo') ? 'todo:' + query.get('todo') : query.get('status');
  if ([...$status.options].some(option => option.value === wanted)) $status.value = wanted;
  // Đổi lựa chọn thì lọc ngay.
  $status.addEventListener('change', filterList);
  // Gõ xong 300ms mới tìm, tránh gọi API theo từng phím.
  $search.addEventListener('input', () => { clearTimeout(typing); typing = setTimeout(filterList, 300); });
  // Chuyển trang.
  const turn = step => run(async () => { page += step; await loadList(); notice(''); });
  el('list-prev').addEventListener('click', () => turn(-1)); el('list-next').addEventListener('click', () => turn(1));
  // Nút Làm mới: tải lại danh sách và đơn đang mở.
  el('refresh-orders').addEventListener('click', () => run(async () => {
    const id = currentId;
    await loadList(); if (id != null) await openRecord(id); notice('');
  }));
  // Lần đầu mở trang: tải danh sách, có ?id thì mở luôn đơn đó.
  run(async () => {
    await loadList();
    const id = new URLSearchParams(window.location.search).get('id');
    if (id) await openRecord(id);
    notice('');
  });
}
// Chỉ chạy khi ở trình duyệt và đúng trang đơn hàng.
if (typeof document !== 'undefined') {
  const root = document.getElementById('order-admin'); if (root) initAdmin(root);
}
// Cho phép test bằng Node import các hàm thuần.
if (typeof module !== 'undefined' && module.exports) {
  module.exports = {orderTargets,shipmentTargets,positiveId,requestJson,canCollect,nextHint};
}
