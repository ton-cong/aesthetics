const money = value => new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(value);
const esc = value => String(value ?? '').replace(/[&<>'"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;' }[c]));

function imageTag(product, className = 'product-image') {
    const image = product.images?.[0];
    return image
        ? `<img class="${className}" src="${esc(image.url)}" alt="${esc(product.name)}" loading="lazy">`
        : `<div class="product-placeholder">Chưa có hình ảnh</div>`;
}

async function loadProducts(query = '') {
    const url = query.trim() ? `/api/products?q=${encodeURIComponent(query.trim())}` : '/api/products';
    const response = await fetch(url);
    if (!response.ok) throw new Error('Không thể tải sản phẩm');
    return response.json();
}

const grid = document.querySelector('#products');
if (grid) {
    loadProducts()
        .then(products => {
            document.querySelector('#product-count').textContent = `${products.length} sản phẩm`;
            grid.innerHTML = products.length
                ? products.map(p => `
                    <a class="product-card" href="/products/${encodeURIComponent(p.id)}">
                        <div class="product-media">${imageTag(p)}</div>
                        <div class="product-info">
                            <h3>${esc(p.name)}</h3>
                            <div class="product-meta">
                                <span class="price">${money(p.price)}</span>
                                <span class="product-cta">Chi tiết →</span>
                            </div>
                        </div>
                    </a>
                `).join('')
                : '<p class="muted col-span-full py-12 text-center">Chưa có sản phẩm nào trong bộ sưu tập.</p>';
        })
        .catch(() => {
            grid.innerHTML = '<p class="error col-span-full py-12 text-center">Không thể tải sản phẩm.</p>';
        });
}

function formatDescription(text) {
    const raw = (text || 'Sản phẩm được tuyển chọn dành cho trải nghiệm chăm sóc tinh tế.').trim();
    const lines = raw.split(/\r?\n+/).map(l => l.trim()).filter(Boolean);
    let html = '';
    let inList = false;

    for (const line of lines) {
        const isBullet = /^[-•*+]\s+/.test(line);
        const isHeading = !isBullet && line.length >= 6 && line.length <= 120 && line === line.toUpperCase() && /[A-ZÀ-Ỹ]/.test(line);

        if (isBullet) {
            if (!inList) {
                html += '<ul class="detail-desc-list">';
                inList = true;
            }
            html += `<li>${esc(line.replace(/^[-•*+]\s+/, ''))}</li>`;
        } else {
            if (inList) {
                html += '</ul>';
                inList = false;
            }
            if (isHeading) {
                html += `<h3 class="detail-desc-heading">${esc(line)}</h3>`;
            } else {
                html += `<p class="detail-desc-p">${esc(line)}</p>`;
            }
        }
    }
    if (inList) html += '</ul>';
    return html;
}

const detail = document.querySelector('#product-detail');
if (detail) {
    const id = location.pathname.split('/').filter(Boolean).pop();
    fetch(`/api/products/${encodeURIComponent(id)}`)
        .then(r => {
            if (!r.ok) throw new Error();
            return r.json();
        })
        .then(product => {
            document.title = `${product.name} — Aesthetics`;
            const images = product.images || [];
            const first = images[0];
            const mainImage = first
                ? `<img src="${esc(first.url)}" alt="${esc(product.name)}">`
                : '<div class="product-placeholder">Chưa có hình ảnh</div>';
            const thumbs = images.length > 1
                ? `<div class="detail-thumbs">${images.map((image, index) => `
                    <button class="detail-thumb${index === 0 ? ' active' : ''}" type="button" data-image-index="${index}">
                        <img src="${esc(image.url)}" alt="Ảnh ${index + 1} của ${esc(product.name)}">
                    </button>
                `).join('')}</div>`
                : '';

            detail.innerHTML = `
                <div class="detail-shell">
                    <section class="detail-gallery-panel">
                        <div class="detail-main-image" id="detail-main-image">${mainImage}</div>
                        ${thumbs}
                    </section>
                    <article class="detail-copy">
                        <p class="eyebrow">AESTHETICS COLLECTION</p>
                        <h1>${esc(product.name)}</h1>
                        <div class="detail-price">${money(product.price)}</div>
                        <div class="detail-rule"></div>
                        <div class="detail-desc-card">
                            <p class="detail-desc-label">Thông tin sản phẩm</p>
                            <div class="detail-description">${formatDescription(product.description)}</div>
                        </div>
                        <div class="detail-note">
                            <span>✦</span>
                            <span>Sản phẩm được tuyển chọn cho nghi thức chăm sóc mỗi ngày.</span>
                        </div>
                    </article>
                </div>
            `;

            document.querySelectorAll('.detail-thumb').forEach(button => {
                button.addEventListener('click', () => {
                    const index = Number(button.dataset.imageIndex);
                    const image = images[index];
                    document.querySelector('#detail-main-image').innerHTML = `<img src="${esc(image.url)}" alt="${esc(image.originalName || product.name)}">`;
                    document.querySelectorAll('.detail-thumb').forEach(item => item.classList.toggle('active', item === button));
                });
            });
        })
        .catch(() => {
            detail.innerHTML = '<p class="error py-12 text-center">Không tìm thấy sản phẩm.</p>';
        });
}
