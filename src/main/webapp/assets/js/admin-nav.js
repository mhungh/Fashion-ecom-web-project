'use strict';
// Trên điện thoại menu cuộn ngang, kéo mục đang mở vào giữa để không bị khuất.
(() => {
  const active = document.querySelector('.admin-tabs [aria-current]');
  if (active) active.parentElement.scrollLeft = active.offsetLeft - (active.parentElement.clientWidth - active.offsetWidth) / 2;
})();
