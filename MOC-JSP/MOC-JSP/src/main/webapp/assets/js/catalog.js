"use strict";

const cart = document.querySelector("#cart");
const bagContent = document.querySelector("#bag-content");
const search = document.querySelector("#search");
const find = document.querySelector("#find");
const filter = document.querySelector(".catalog-filters");
const currency = new Intl.NumberFormat("vi-VN", { maximumFractionDigits: 2 });

const activeLink = Array.from(document.querySelectorAll("header nav a")).find(link => link.search === location.search);
if (activeLink) activeLink.setAttribute("aria-current", "page");
if (filter) filter.addEventListener("change", () => filter.requestSubmit());
search.onclick = () => {
    find.hidden = !find.hidden;
    search.setAttribute("aria-expanded", String(!find.hidden));
    if (!find.hidden) find.elements.q.focus();
};
document.querySelector("#bag").onclick = () => cart.showModal();
document.querySelector("#close").onclick = document.querySelector("#continue").onclick = () => cart.close();

function selectPhoto(button) {
    const gallery = button.closest(".gallery");
    gallery.querySelector("img").src = button.querySelector("img").src;
    for (const item of gallery.querySelectorAll("button")) {
        item.setAttribute("aria-pressed", String(item === button));
    }
}

function showGallery(article, index) {
    const gallery = article.querySelector(".gallery");
    for (const item of gallery.querySelectorAll("button")) {
        item.hidden = item.dataset.gallery !== index;
        item.setAttribute("aria-pressed", "false");
    }
    const first = gallery.querySelector("button:not([hidden])");
    gallery.querySelector("img").hidden = !first;
    gallery.querySelector(".no-image").hidden = Boolean(first);
    if (first) selectPhoto(first);
}

function showCover(article, option) {
    const link = article.querySelector("figure a");
    const url = new URL(link.href);
    url.searchParams.set("color", option.title);
    link.href = article.querySelector("h3 a").href = url.href;
    if (option.dataset.front === "0") {
        const placeholder = document.createElement("span");
        placeholder.className = "no-image";
        placeholder.textContent = "MỘC";
        link.replaceChildren(placeholder);
        return;
    }
    const media = article.querySelector("form").getAttribute("action").replace(/\/store\/bag$/, "/media?id=");
    const front = new Image();
    front.alt = article.querySelector("h3").textContent + " – " + option.title;
    front.src = media + option.dataset.front;
    const closeup = new Image();
    closeup.alt = "";
    closeup.className = option.dataset.zoom === "true" ? "close-up crop" : "close-up";
    closeup.src = media + option.dataset.closeup;
    link.replaceChildren(front, closeup);
}

function selectColor(form, button) {
    const article = form.closest("article");
    const option = button || form.querySelector('[data-initial="true"]');
    const quick = form.classList.contains("quick-buy");
    const submit = form.querySelector('[type="submit"]');
    form.elements.variantId.value = "";
    submit.disabled = true;
    submit.hidden = quick;
    for (const swatch of form.querySelectorAll("[data-color]")) {
        swatch.setAttribute("aria-pressed", String(swatch === button));
    }
    option.parentElement.querySelector("span[aria-live]").textContent = button ? button.title : "Chọn màu";
    for (const group of form.querySelectorAll("[data-group]")) {
        group.hidden = !button || group.dataset.group !== option.dataset.color;
        group.querySelector("small").hidden = Boolean(group.querySelector("button:enabled"));
        for (const size of group.querySelectorAll("button")) size.setAttribute("aria-pressed", "false");
    }
    const prices = form.querySelectorAll('[data-group="' + option.dataset.color + '"] button');
    const min = Math.min(...Array.from(prices, item => Number(item.dataset.price)));
    article.querySelector(".price").textContent = currency.format(min) + " ₫";
    if (quick) showCover(article, option);
    else showGallery(article, option.dataset.color);
}

for (const toggle of document.querySelectorAll(".toggle")) {
    toggle.onclick = () => {
        const form = document.getElementById(toggle.getAttribute("aria-controls"));
        form.hidden = !form.hidden;
        toggle.setAttribute("aria-expanded", String(!form.hidden));
        toggle.textContent = form.hidden ? "Chọn màu & kích cỡ" : "Đóng lựa chọn";
        if (form.hidden) selectColor(form, null);
    };
}

for (const button of document.querySelectorAll("[data-gallery]")) {
    button.onclick = () => selectPhoto(button);
}
for (const form of document.querySelectorAll(".quick-buy, .buy")) {
    if (form.classList.contains("buy")) selectColor(form, form.querySelector('[data-initial="true"]'));
    for (const color of form.querySelectorAll("[data-color]")) {
        color.onclick = () => selectColor(form, color);
    }
    for (const size of form.querySelectorAll("[data-id]")) {
        size.onclick = () => {
            for (const other of size.parentElement.querySelectorAll("button")) {
                other.setAttribute("aria-pressed", String(other === size));
            }
            form.elements.variantId.value = size.dataset.id;
            form.closest("article").querySelector(".price").textContent = currency.format(size.dataset.price) + " ₫";
            const submit = form.querySelector('[type="submit"]');
            submit.disabled = false;
            submit.hidden = false;
        };
    }
}

// Servlet tính lại giá và kiểm tra tồn. JSP trả về nội dung giỏ hàng đã cập nhật.
document.addEventListener("submit", async event => {
    const form = event.target;
    if (!form.matches(".quick-buy, .buy, .quantity")) return;
    event.preventDefault();
    if (cart.hasAttribute("aria-busy")) return;
    const data = new URLSearchParams(new FormData(form));
    if (event.submitter && event.submitter.name === "action") data.set("action", event.submitter.value);
    cart.setAttribute("aria-busy", "true");
    try {
        const response = await fetch(form.getAttribute("action"), { method: "POST", body: data });
        if (!response.ok && response.status !== 409) throw new Error();
        bagContent.innerHTML = await response.text();
        const count = bagContent.querySelector("#lines").dataset.count;
        document.querySelector("#count").textContent = count;
        document.querySelector("#bag").setAttribute("aria-label", "Giỏ hàng, " + count + " sản phẩm");
        if (!cart.open) cart.showModal();
    } catch {
        alert("Không thể cập nhật giỏ hàng. Vui lòng tải lại trang.");
    } finally {
        cart.removeAttribute("aria-busy");
    }
});
