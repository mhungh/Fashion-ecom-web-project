'use strict';

const search = document.getElementById('search');
const find = document.getElementById('find');
if (search && find) {
    search.hidden = false;
    find.hidden = true;
    search.setAttribute('aria-expanded', 'false');
    search.addEventListener('click', () => {
        find.hidden = !find.hidden;
        search.setAttribute('aria-expanded', String(!find.hidden));
        if (!find.hidden) find.elements.q.focus();
    });
}

const mainImage = document.getElementById('main-image');
document.querySelectorAll('.thumb').forEach(button => {
    button.addEventListener('click', () => {
        if (!mainImage) return;
        mainImage.src = button.dataset.src;
        document.querySelectorAll('.thumb').forEach(thumb => {
            thumb.setAttribute('aria-pressed', String(thumb === button));
        });
    });
});

const variantForm = document.getElementById('variant-form');
if (variantForm) {
    const select = document.getElementById('variant');
    const quantity = document.getElementById('quantity');
    const submit = document.getElementById('add-cart');
    const price = document.getElementById('variant-price');
    const stock = document.getElementById('variant-stock');
    const controls = document.getElementById('moc-variant-controls');
    const options = Array.from(select.options).filter(option => option.value);
    const colors = [...new Set(options.map(option => option.dataset.color))];
    let selectedColor = null;

    function money(amount) {
        const [whole, fraction = ''] = amount.split('.');
        const decimals = fraction.replace(/0+$/, '');
        return whole.replace(/\B(?=(\d{3})+(?!\d))/g, '.') + (decimals ? ',' + decimals : '') + ' ₫';
    }

    function cents(amount) {
        const [whole, fraction = ''] = amount.split('.');
        return BigInt(whole) * 100n + BigInt(fraction.padEnd(2, '0').slice(0, 2));
    }

    function refresh() {
        const option = select.selectedOptions[0];
        const available = Number(option?.dataset.stock || 0);
        const amount = option?.dataset.price;
        const candidates = options.filter(item => !selectedColor || item.dataset.color === selectedColor);
        const minimum = candidates.reduce((best, item) => best === null || cents(item.dataset.price) < cents(best) ? item.dataset.price : best, null);
        price.textContent = amount ? money(amount) : minimum ? 'Từ ' + money(minimum) : '';
        stock.textContent = !option?.value ? 'Vui lòng chọn màu và kích cỡ.' : available > 0 ? 'Còn ' + available + ' sản phẩm' : 'Hết hàng';
        quantity.disabled = available <= 0;
        quantity.max = String(Math.max(available, 1));
        if (available > 0 && Number(quantity.value) > available) quantity.value = String(available);
        if (submit) submit.disabled = available <= 0;
    }

    function choice(label, pressed, disabled, handler) {
        const button = document.createElement('button');
        button.type = 'button';
        button.textContent = label;
        button.disabled = disabled;
        button.setAttribute('aria-pressed', String(pressed));
        button.addEventListener('click', handler);
        return button;
    }

    function renderChoices() {
        const colorGroup = document.createElement('fieldset');
        colorGroup.className = 'variant';
        colorGroup.setAttribute('aria-label', 'Chọn màu');
        for (const color of colors) {
            colorGroup.append(choice(color, color === selectedColor, false, () => {
                selectedColor = color;
                select.value = '';
                renderChoices();
                refresh();
                const focused = Array.from(controls.querySelectorAll('.variant button'))
                    .find(button => button.getAttribute('aria-pressed') === 'true');
                if (focused) focused.focus();
            }));
        }
        const sizeGroup = document.createElement('fieldset');
        sizeGroup.className = 'choices';
        sizeGroup.setAttribute('aria-label', 'Chọn kích cỡ');
        for (const option of options.filter(item => item.dataset.color === selectedColor)) {
            sizeGroup.append(choice(option.dataset.size, option.value === select.value, option.disabled, event => {
                select.value = option.value;
                Array.from(sizeGroup.children).forEach(button => button.setAttribute('aria-pressed', String(button === event.currentTarget)));
                refresh();
            }));
        }
        controls.replaceChildren(colorGroup, sizeGroup);
    }

    if (colors.length > 0) {
        selectedColor = select.selectedOptions[0]?.dataset.color || colors[0];
        renderChoices();
        controls.hidden = false;
        select.hidden = true; // Giữ select làm nguồn variantId duy nhất khi submit.
        select.required = false;
    }
    select.addEventListener('change', refresh);
    variantForm.addEventListener('submit', event => {
        if (!submit || !select.value || select.selectedOptions[0]?.disabled || Number(select.selectedOptions[0]?.dataset.stock || 0) <= 0) {
            event.preventDefault();
            refresh();
        }
    });
    refresh();
}
