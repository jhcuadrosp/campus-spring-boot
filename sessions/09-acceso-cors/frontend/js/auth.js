'use strict';
const TOKEN_KEY = 'commerce.s09.accessToken';
window.commerceAuth = {
    get token() { return localStorage.getItem(TOKEN_KEY); },
    clear(message = '') {
        localStorage.removeItem(TOKEN_KEY);
        document.getElementById('customer-panel').hidden = true;
        document.querySelectorAll('dialog[open]').forEach(dialog => dialog.close());
        document.getElementById('admin-panel').hidden = true;
        document.getElementById('login-panel').hidden = false;
        document.getElementById('login-error').textContent = message;
        document.getElementById('identity').textContent = '';
        document.getElementById('password').value = '';
    }
};
async function showVerifiedPanel() {
    // Consultamos una ruta protegida: no confiamos en decodificar el JWT en el navegador.
    const token = window.commerceAuth.token;
    const user = await api('/api/auth/me');
    if (window.commerceAuth.token !== token) return;
    document.getElementById('password').value = '';
    document.getElementById('identity').textContent = 'Sesión de ' + user.username;
    document.getElementById('login-panel').hidden = true;
    if (!user.roles.includes('ADMIN')) {
        document.getElementById('customer-identity').textContent = user.username + ' · ' + user.roles.join(', ');
        document.getElementById('customer-panel').hidden = false;
        return;
    }
    document.getElementById('admin-panel').hidden = false;
    notice('Sesión iniciada. Ya puedes administrar el catálogo.');
    await loadCategories();
    await loadProducts();
}

// Los dos scripts con defer ya están disponibles cuando se dispara este evento.
document.addEventListener('DOMContentLoaded', async () => {
    if (!window.commerceAuth.token) return;
    const button = document.getElementById('login-button');
    button.disabled = true;
    try {
        await showVerifiedPanel();
    } catch (error) {
        document.getElementById('login-error').textContent = failure(error);
    } finally {
        button.disabled = false;
    }
});

// Al cambiar de cuenta o cerrar sesión en otra pestaña, vuelve a comprobar la identidad.
window.addEventListener('storage', event => {
    if (event.storageArea === localStorage && (event.key === TOKEN_KEY || event.key === null)) {
        window.location.reload();
    }
});

document.getElementById('customer-logout').addEventListener('click', () => window.commerceAuth.clear());
document.getElementById('logout').addEventListener('click', () => {
    window.commerceAuth.clear('Sesión cerrada.');
});
document.getElementById('login-form').addEventListener('submit', async event => {
    event.preventDefault();
    const button = document.getElementById('login-button');
    if (button.disabled) return;
    button.disabled = true;
    document.getElementById('login-error').textContent = '';
    try {
        const result = await api('/api/auth/login', {method: 'POST', headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({username: document.getElementById('username').value,
                password: document.getElementById('password').value})});
        localStorage.setItem(TOKEN_KEY, result.accessToken);
        await showVerifiedPanel();
    } catch (error) { document.getElementById('login-error').textContent = failure(error); }
    finally { button.disabled = false; }
});
