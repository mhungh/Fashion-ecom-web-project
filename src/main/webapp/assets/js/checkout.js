'use strict';
// Progressive enhancement only; the database idempotency key is the real duplicate guard.
const placeForm = document.getElementById('place-order-form');
if (placeForm) {
  const button = placeForm.querySelector('button[type="submit"]');
  const initialLabel = button.textContent;
  let submitting = false;
  placeForm.addEventListener('submit', event => {
    if (submitting) { event.preventDefault(); return; }
    submitting = true;
    button.disabled = true;
    button.textContent = 'Đang xử lý…';
  });
  window.addEventListener('pageshow', () => {
    submitting = false; button.disabled = false; button.textContent = initialLabel;
  });
}
