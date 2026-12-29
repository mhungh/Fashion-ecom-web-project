// Đổi tỉnh/thành thì nạp lại danh sách phường/xã tương ứng.
'use strict';
const province = document.getElementById('city');
const ward = document.getElementById('ward');
if (province && ward) {
  const data = fetch(province.dataset.units).then(response => {
    if (!response.ok) throw new Error(response.status);
    return response.json();
  });
  province.addEventListener('change', async () => {
    // Khóa ô phường trong lúc nạp để không gửi phường của tỉnh cũ.
    ward.disabled = true;
    ward.replaceChildren(new Option('Chọn phường / xã', ''));
    try {
      const chosen = province.value;
      const list = (await data)[chosen] || [];
      if (chosen !== province.value) return;
      list.slice().sort((a, b) => a.localeCompare(b, 'vi')).forEach(name => ward.add(new Option(name, name)));
      ward.disabled = false;
    } catch (error) {
      ward.replaceChildren(new Option('Không tải được danh sách, hãy tải lại trang', ''));
      ward.disabled = false;
    }
  });
}
