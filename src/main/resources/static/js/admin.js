const authToken = () => localStorage.getItem('admin_token');
const adminHeaders = () => authToken() ? {'Authorization': `Bearer ${authToken()}`} : {};
const adminJson = () => ({...adminHeaders(), 'Content-Type': 'application/json'});
const adminEsc = value => String(value ?? '').replace(/[&<>'"]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#39;','"':'&quot;'}[c]));
const csrfToken = () => { const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/); return match ? decodeURIComponent(match[1]) : ''; };
let issuedCsrfToken = '';
async function ensureCsrfToken() {
    let token = csrfToken() || issuedCsrfToken;
    if (!token) {
        const response = await fetch('/api/auth/csrf', {credentials: 'same-origin'});
        if (!response.ok) throw new Error('Không thể khởi tạo bảo mật. Vui lòng tải lại trang.');
        issuedCsrfToken = (await response.json()).token || '';
        token = csrfToken() || issuedCsrfToken;
    }
    return token;
}
async function api(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = {...adminHeaders(), ...(options.headers || {})};
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) headers['X-XSRF-TOKEN'] = await ensureCsrfToken();
    const response = await fetch(url, {...options, credentials: 'same-origin', headers});
    if (response.status === 401) { location.href = '/admin/login'; throw new Error('Phiên đăng nhập đã hết hạn.'); }
    return response;
}
async function responseError(response, fallback) {
    try { const body = await response.json(); return body.error || body.message || fallback; }
    catch { try { return (await response.text()) || fallback; } catch { return fallback; } }
}

const loginForm = document.querySelector('#login-form');
if (loginForm) loginForm.addEventListener('submit', async event => {
    event.preventDefault();
    const error = document.querySelector('#login-error');
    try {
        const response = await fetch('/api/auth/login', {method: 'POST', headers: {'Content-Type': 'application/json'}, credentials: 'same-origin', body: JSON.stringify(Object.fromEntries(new FormData(loginForm)))});
        if (!response.ok) throw new Error('Username hoặc password không đúng.');
        const result = await response.json();
        localStorage.setItem('admin_token', result.token);
        location.href = '/admin/dashboard';
    } catch (exception) { error.textContent = exception.message; }
});

const adminList = document.querySelector('#admin-products');
const dialog = document.querySelector('#product-dialog');
const productForm = document.querySelector('#product-form');
let products = [];
let pendingFiles = [];
const fileInput = document.querySelector('input[name="files"]');

if (dialog) dialog.querySelectorAll('button[value="cancel"]').forEach(button => button.addEventListener('click', event => { event.preventDefault(); dialog.close(); }));
if (fileInput) {
    const selectedImages = document.createElement('div');
    selectedImages.id = 'selected-images';
    selectedImages.className = 'image-list mt-3';
    fileInput.parentElement.insertAdjacentElement('afterend', selectedImages);
    fileInput.addEventListener('change', () => {
        const keys = new Set(pendingFiles.map(file => `${file.name}:${file.size}:${file.lastModified}`));
        [...fileInput.files].forEach(file => {
            const key = `${file.name}:${file.size}:${file.lastModified}`;
            if (!keys.has(key)) { pendingFiles.push(file); keys.add(key); }
        });
        const transfer = new DataTransfer();
        pendingFiles.forEach(file => transfer.items.add(file));
        fileInput.files = transfer.files;
        selectedImages.innerHTML = pendingFiles.map(file => `<div class="image-item"><img src="${URL.createObjectURL(file)}" alt="${adminEsc(file.name)}"><span class="image-count">✓</span></div>`).join('');
    });
}

async function refreshAdmin(query = '') {
    const url = query.trim() ? `/api/products?q=${encodeURIComponent(query.trim())}` : '/api/products';
    const response = await api(url);
    if (!response.ok) throw new Error(await responseError(response, 'Không thể tải sản phẩm.'));
    products = await response.json();
    adminList.innerHTML = products.length ? products.map(product => {
        const images = product.images || [];
        const gallery = images.length ? images.slice(0, 4).map(image => `<img class="h-20 w-20 rounded-xl object-cover" src="${adminEsc(image.url)}" alt="${adminEsc(product.name)}">`).join('') : '<div class="grid h-20 w-20 place-items-center rounded-xl bg-sand text-xs text-stone-400">No image</div>';
        const extra = images.length > 4 ? `<span class="absolute bottom-1 right-1 rounded-full bg-ink px-2 py-1 text-[10px] text-white">+${images.length - 4}</span>` : '';
        return `<article class="group overflow-hidden rounded-2xl border border-line bg-white shadow-sm transition hover:-translate-y-0.5 hover:shadow-lg"><div class="flex flex-col gap-5 p-5 sm:flex-row sm:items-center"><div class="relative flex shrink-0 gap-2 overflow-hidden">${gallery}${extra}</div><div class="min-w-0 flex-1"><div class="mb-2 flex items-center gap-2"><span class="rounded-full bg-sand px-2.5 py-1 text-[10px] font-bold tracking-[.12em] text-clay">${images.length} ẢNH</span></div><h3 class="truncate font-display text-2xl text-ink">${adminEsc(product.name)}</h3><p class="mt-1 line-clamp-2 text-sm text-stone-500">${adminEsc(product.description || 'Chưa có mô tả')}</p><span class="mt-3 block text-sm font-semibold text-clay">${new Intl.NumberFormat('vi-VN', {style: 'currency', currency: 'VND'}).format(product.price)}</span></div><div class="flex shrink-0 gap-2"><button data-edit="${product.id}" class="rounded-xl border border-line px-4 py-2 text-sm transition hover:border-ink">Sửa</button><button data-delete="${product.id}" class="rounded-xl bg-red-600 px-4 py-2 text-sm text-white transition hover:bg-red-700">Xóa</button></div></div></article>`;
    }).join('') : '<p class="muted">Chưa có sản phẩm.</p>';
}

function openProduct(product) {
    productForm.reset();
    pendingFiles = [];
    if (fileInput) fileInput.value = '';
    productForm.id.value = product?.id || '';
    productForm.name.value = product?.name || '';
    productForm.price.value = product?.price || '';
    productForm.description.value = product?.description || '';
    document.querySelector('#dialog-title').textContent = product ? 'Chỉnh sửa sản phẩm' : 'Thêm sản phẩm';
    document.querySelector('#admin-error').textContent = '';
    const selected = document.querySelector('#selected-images');
    if (selected) selected.innerHTML = '';
    document.querySelector('#current-images').innerHTML = (product?.images || []).map(image => `<div class="image-item"><img src="${adminEsc(image.url)}" alt="${adminEsc(image.originalName || 'Ảnh sản phẩm')}"><button type="button" data-image="${image.id}">×</button></div>`).join('');
    dialog.showModal();
}

if (adminList) {
    refreshAdmin().catch(error => document.querySelector('#admin-error').textContent = error.message || 'Không thể tải dữ liệu.');
    const adminSearchForm = document.querySelector('#admin-search-form');
    const adminSearchInput = document.querySelector('#admin-search');
    adminSearchForm?.addEventListener('submit', event => {
        event.preventDefault();
        refreshAdmin(adminSearchInput?.value || '').catch(error => {
            document.querySelector('#admin-error').textContent = error.message || 'KhÃ´ng thá»ƒ táº£i dá»¯ liá»‡u.';
        });
    });
    document.querySelector('#new-product').addEventListener('click', () => openProduct());
    adminList.addEventListener('click', async event => {
        const edit = event.target.dataset.edit;
        const del = event.target.dataset.delete;
        if (edit) { const response = await api(`/api/products/${edit}`); if (response.ok) openProduct(await response.json()); }
        if (del && confirm('Xóa sản phẩm này?')) { const response = await api(`/api/products/${del}`, {method: 'DELETE'}); if (!response.ok) document.querySelector('#admin-error').textContent = await responseError(response, 'Không thể xóa sản phẩm.'); else refreshAdmin(); }
    });
    document.querySelector('#logout').addEventListener('click', async () => { await api('/api/auth/logout', {method: 'POST'}); localStorage.removeItem('admin_token'); location.href = '/admin/login'; });
    document.querySelector('#current-images').addEventListener('click', async event => {
        const image = event.target.dataset.image;
        if (!image) return;
        const response = await api(`/api/products/${productForm.id.value}/images/${image}`, {method: 'DELETE'});
        if (!response.ok) document.querySelector('#admin-error').textContent = await responseError(response, 'Không thể xóa hình ảnh.');
        else { const latest = await api(`/api/products/${productForm.id.value}`); if (latest.ok) openProduct(await latest.json()); }
    });
    productForm.addEventListener('submit', async event => {
        if (event.submitter?.value === 'cancel') { event.preventDefault(); dialog.close(); return; }
        event.preventDefault();
        const error = document.querySelector('#admin-error');
        const id = productForm.id.value;
        const response = await api(id ? `/api/products/${id}` : '/api/products', {method: id ? 'PUT' : 'POST', headers: adminJson(), body: JSON.stringify({name: productForm.name.value, price: Number(productForm.price.value), description: productForm.description.value})});
        if (!response.ok) { error.textContent = await responseError(response, 'Không thể lưu sản phẩm.'); return; }
        const saved = await response.json();
        const files = productForm.files.files;
        if (files.length) {
            const form = new FormData();
            [...files].forEach(file => form.append('files', file));
            const upload = await api(`/api/products/${saved.id}/images`, {method: 'POST', body: form});
            if (!upload.ok) {
                if (!id) await api(`/api/products/${saved.id}`, {method: 'DELETE'}).catch(() => {});
                error.textContent = await responseError(upload, 'Không thể upload hình ảnh.');
                return;
            }
        }
        dialog.close();
        refreshAdmin();
    });
}
