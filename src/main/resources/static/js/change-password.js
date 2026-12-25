const passwordDialog = document.querySelector('#password-dialog');
const passwordForm = document.querySelector('#password-form');
const passwordError = document.querySelector('#password-error');
const passwordToken = () => localStorage.getItem('admin_token');
const csrfToken = () => {
    const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
    return match ? decodeURIComponent(match[1]) : '';
};

if (passwordDialog && passwordForm) {
    document.querySelector('#change-password')?.addEventListener('click', () => {
        passwordForm.reset();
        passwordError.textContent = '';
        passwordDialog.showModal();
    });
    passwordDialog.querySelectorAll('button[value="cancel"]').forEach(button => button.addEventListener('click', event => {
        event.preventDefault();
        passwordDialog.close();
    }));
    passwordForm.addEventListener('submit', async event => {
        if (event.submitter?.value === 'cancel') return;
        event.preventDefault();
        passwordError.textContent = '';
        const data = Object.fromEntries(new FormData(passwordForm));
        if (data.newPassword !== data.confirmPassword) {
            passwordError.textContent = 'Mật khẩu xác nhận không khớp.';
            return;
        }
        try {
            const response = await fetch('/api/auth/change-password', {
                method: 'POST',
                credentials: 'same-origin',
                headers: {
                    'Authorization': `Bearer ${passwordToken()}`,
                    'Content-Type': 'application/json',
                    'X-XSRF-TOKEN': csrfToken()
                },
                body: JSON.stringify(data)
            });
            if (!response.ok) {
                let message = 'Không thể đổi mật khẩu.';
                try { message = (await response.json()).error || message; } catch { }
                throw new Error(message);
            }
            const result = await response.json();
            if (result.token) localStorage.setItem('admin_token', result.token);
            passwordDialog.close();
            alert('Đổi mật khẩu thành công.');
        } catch (error) {
            passwordError.textContent = error.message;
        }
    });
}
