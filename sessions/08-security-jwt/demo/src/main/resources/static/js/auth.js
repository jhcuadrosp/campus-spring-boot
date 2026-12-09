 'use strict';
// Memoria de la pestaña: no localStorage, sessionStorage ni cookies de autenticación.
window.commerceAuth = {
    token: null,
    clear(message = '') {
        this.token = null;
        document.querySelectorAll('dialog[open]').forEach(dialog => dialog.close());
        document.getElementById('admin-panel').hidden = true;
        document.getElementById('login-panel').hidden = false;
        document.getElementById('login-error').textContent = message;
        document.getElementById('identity').textContent = '';
        document.getElementById('password').value = '';
    }
};
document.getElementById('logout').addEventListener('click', () => {
    window.commerceAuth.clear('Sesión cerrada en esta pestaña.');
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
        window.commerceAuth.token = result.accessToken;
        // Consultamos una ruta protegida: no confiamos en decodificar el JWT en el navegador.
        const user = await api('/api/auth/me');
        document.getElementById('password').value = '';
        document.getElementById('identity').textContent = 'Sesión de ' + user.username;
        document.getElementById('login-panel').hidden = true;
        document.getElementById('admin-panel').hidden = false;
        notice('Sesión iniciada. Ya puedes administrar el catálogo.');
        await loadCategories();
        await loadProducts();
    } catch (error) { window.commerceAuth.clear(failure(error)); }
    finally { button.disabled = false; }
});
