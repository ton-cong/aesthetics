const searchForm = document.querySelector('#product-search-form');
const searchInput = document.querySelector('#product-search');
const searchGrid = document.querySelector('#products');

if (searchForm && searchInput && searchGrid) {
    const searchEsc = value => String(value ?? '').replace(/[&<>'"]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#39;','"':'&quot;'}[c]));
    const searchMoney = value => new Intl.NumberFormat('vi-VN', {style: 'currency', currency: 'VND'}).format(value);
    const renderSearchResults = products => {
        document.querySelector('#product-count').textContent = `${products.length} sản phẩm`;
        searchGrid.innerHTML = products.length ? products.map(product => {
            const image = product.images?.[0];
            const media = image
                ? `<img class="product-image" src="${searchEsc(image.url)}" alt="${searchEsc(product.name)}" loading="lazy">`
                : '<div class="product-placeholder">Chưa có hình ảnh</div>';
            return `<a class="product-card" href="/products/${encodeURIComponent(product.id)}"><div class="product-media">${media}</div><div class="product-info"><h3>${searchEsc(product.name)}</h3><div class="product-meta"><span class="price">${searchMoney(product.price)}</span><span class="product-cta">Chi tiết →</span></div></div></a>`;
        }).join('') : '<p class="muted col-span-full py-12 text-center">Không tìm thấy sản phẩm.</p>';
    };
    const runSearch = async () => {
        const query = searchInput.value.trim();
        const response = await fetch(query ? `/api/products?q=${encodeURIComponent(query)}` : '/api/products');
        if (!response.ok) throw new Error('Không thể tìm kiếm sản phẩm');
        renderSearchResults(await response.json());
    };
    searchForm.addEventListener('submit', event => {
        event.preventDefault();
        runSearch().catch(() => { searchGrid.innerHTML = '<p class="error col-span-full py-12 text-center">Không thể tìm kiếm sản phẩm.</p>'; });
    });
}
