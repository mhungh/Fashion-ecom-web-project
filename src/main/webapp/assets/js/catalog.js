'use strict';
document.querySelectorAll('.thumb').forEach(button => {
  button.addEventListener('click', () => {
    document.getElementById('main-image').src = button.dataset.src;
  });
});
const form = document.getElementById('variant-form');
if (form) {
  const variant = document.getElementById('variant');
  const quantity = document.getElementById('quantity');
  const button = document.getElementById('add-cart');
  const message = document.getElementById('cart-result');
  let busy = false;
  function refresh() {
    const selected = variant.selectedOptions[0];
    const stock = Number(selected?.dataset.stock || 0);
    // Format decimal string without using floating-point money for calculations.
    const price = selected?.dataset.price || '0';
    const parts = price.split('.');
    const formatted = parts[0].replace(/\B(?=(\d{3})+(?!\d))/g, '.') + (parts[1] && Number(parts[1]) ? ',' + parts[1] : '');
    document.getElementById('variant-price').textContent = formatted + ' ₫';
    document.getElementById('variant-stock').textContent = stock > 0 ? 'Còn ' + stock + ' sản phẩm' : 'Hết hàng';
    quantity.max = String(Math.max(stock, 1));
    quantity.disabled = stock === 0;
    if (Number(quantity.value) > stock && stock > 0) quantity.value = String(stock);
    if (button) button.disabled = busy || stock === 0;
  }
  variant.addEventListener('change', () => { message.textContent = ''; refresh(); });
  form.addEventListener('submit', async event => {
    event.preventDefault();
    if (!button || busy || button.disabled || !form.reportValidity()) return;
    busy = true; refresh();
    message.textContent = 'Đang thêm vào giỏ…';
    try {
      const result = await fetch(form.action, {method: 'POST', body: new URLSearchParams(new FormData(form)), credentials: 'same-origin'});
      const text = await result.text();
      message.textContent = result.ok ? 'Đã thêm vào giỏ hàng.' : (result.status === 401 ? 'Phiên đăng nhập đã hết hạn.' : text.slice(0, 200));
    } catch (_) { message.textContent = 'Không thể kết nối. Kiểm tra giỏ hàng trước khi thử lại.'; }
    finally { busy = false; refresh(); }
  });
  refresh();
}
