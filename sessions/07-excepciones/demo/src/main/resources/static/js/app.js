'use strict';
// Un único origen: Spring Boot sirve esta página y /api. No necesitamos CORS.
const $ = id => document.getElementById(id);
let pendingDelete = null;
let loadingVersion = 0;
let mutationBusy = false;
const money = new Intl.NumberFormat('es-CO', {minimumFractionDigits: 2, maximumFractionDigits: 2});

async function api(path, options = {}) {
    const response = await fetch(path, options);
    if (!response.ok) {
        const messages = {400: 'Revisa los campos: nombre, precio, disponibilidad y categoría son obligatorios.',
            404: 'El producto o la categoría ya no existe. Actualiza el catálogo.',
            409: 'La operación entra en conflicto con los datos actuales.',
            415: 'El servidor requiere un cuerpo JSON.'};
        // ProblemDetail: detail explica el error y errors agrupa mensajes por campo.
        // Si un proxy devuelve HTML o un cuerpo vacío, conservar un mensaje de respaldo.
        let problem = null;
        try { problem = await response.json(); } catch { /* No toda respuesta fallida contiene JSON. */ }
        let message = problem && typeof problem.detail === 'string'
            ? problem.detail : (messages[response.status] || 'No se pudo completar la operación (HTTP ' + response.status + ').');
        if (problem && problem.errors && typeof problem.errors === 'object') {
            for (const [field, errors] of Object.entries(problem.errors)) {
                if (Array.isArray(errors)) message += ' ' + field + ': ' + errors.join(' ');
            }
        }
        if (response.status >= 500 && problem && typeof problem.instance === 'string') {
            message += ' Referencia: ' + problem.instance;
        }
        throw new Error(message);
    }
    // DELETE devuelve 204 sin JSON: no intentar leerlo.
    return response.status === 204 ? null : response.json();
}
function notice(message, error = false) {
    $('notice').textContent = message;
    $('notice').classList.toggle('error', error);
}
function failure(error) {
    return error instanceof TypeError ? 'No hay conexión con la API. Comprueba que Spring Boot esté ejecutándose.' : error.message;
}
function filterPath() {
    const mode = $('mode').value;
    if (mode === 'category') {
        if (!$('filter-category').value) throw new Error('Selecciona una categoría.');
        return '/api/products?categoryId=' + encodeURIComponent($('filter-category').value);
    }
    if (mode === 'available') return '/api/products/available';
    if (mode === 'price') {
        if (!$('max-price').value || !$('max-price').checkValidity()) throw new Error('Introduce un precio máximo válido.');
        return '/api/products/by-price?maxPrice=' + encodeURIComponent($('max-price').value);
    }
    return '/api/products';
}
async function loadProducts() {
    const version = ++loadingVersion;
    $('products').setAttribute('aria-busy', 'true');
    $('count').textContent = 'Cargando…';
    try {
        const data = await api(filterPath());
        if (version !== loadingVersion) return;
        render(data);
        $('count').textContent = data.length + (data.length === 1 ? ' producto' : ' productos');
        return true;
    } catch (error) {
        if (version !== loadingVersion) return;
        $('products').replaceChildren();
        $('count').textContent = 'Catálogo no disponible';
        notice(failure(error) + ' Puedes volver a intentar con Aplicar filtro.', true);
        return false;
    } finally {
        if (version === loadingVersion) $('products').setAttribute('aria-busy', 'false');
    }
}
function render(products) {
    $('products').replaceChildren();
    if (!products.length) {
        const empty = document.createElement('p');
        empty.className = 'empty';
        empty.textContent = 'No encontramos productos con este filtro. Prueba otra búsqueda.';
        $('products').append(empty);
    }
    products.forEach(product => {
        const card = $('card-template').content.cloneNode(true);
        // textContent evita interpretar como HTML los nombres recibidos de la API.
        card.querySelector('h3').textContent = product.name;
        card.querySelector('.category-name').textContent = product.category?.name || 'Sin categoría';
        card.querySelector('.price').textContent = '$ ' + money.format(product.price);
        const badge = card.querySelector('.badge');
        badge.textContent = product.available ? '● Disponible' : '○ No disponible';
        badge.classList.toggle('unavailable', !product.available);
        card.querySelector('.edit').addEventListener('click', () => editProduct(product.id));
        card.querySelector('.remove').setAttribute('aria-label', 'Eliminar ' + product.name);
        card.querySelector('.remove').addEventListener('click', () => {
            pendingDelete = product.id;
            $('delete-description').textContent = 'Se eliminará «' + product.name
                + '» del catálogo. Primero debe estar no disponible: usa Editar y desmarca Disponible.';
            $('delete-error').textContent = '';
            $('confirmation').showModal();
        });
        $('products').append(card);
    });
}
async function loadCategories() {
    const categories = await api('/api/categories');
    for (const id of ['category', 'filter-category']) {
        const previousValue = $(id).value;
        $(id).replaceChildren(new Option('Selecciona una categoría', ''));
        categories.forEach(category => $(id).add(new Option(category.name, category.id)));
        if (id === 'filter-category') $(id).value = previousValue;
    }
}
async function openEditor(id = null) {
    $('new-product').disabled = true;
    try {
        await loadCategories();
        const product = id === null ? null : await api('/api/products/' + id);
        $('product-form').reset();
        $('product-id').value = product ? product.id : '';
        $('editor-title').textContent = product ? 'Editar producto' : 'Nuevo producto';
        $('form-error').textContent = '';
        if (product) {
            $('name').value = product.name;
            $('price').value = product.price;
            $('category').value = product.category.id;
            $('available').checked = product.available;
        }
        if (!$('editor').open) $('editor').showModal();
    } catch (error) { notice(failure(error), true); }
    finally { $('new-product').disabled = false; }
}
function editProduct(id) { return openEditor(id); }
function setBusy(busy) {
    mutationBusy = busy;
    document.querySelectorAll('dialog button').forEach(button => button.disabled = busy);
}
$('product-form').addEventListener('submit', async event => {
    event.preventDefault();
    if (mutationBusy || !$('product-form').reportValidity()) return;
    if (!$('name').value.trim()) { $('form-error').textContent = 'El nombre no puede estar en blanco.'; return; }
    const id = $('product-id').value;
    // Contrato ProductRequest: cuatro campos, sin ID ni objeto Category anidado.
    const body = {name: $('name').value.trim(), price: Number($('price').value),
        available: $('available').checked, categoryId: Number($('category').value)};
    setBusy(true);
    $('form-error').textContent = '';
    try {
        await api('/api/products' + (id ? '/' + id : ''), {
            method: id ? 'PUT' : 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(body)
        });
        $('editor').close();
        if (await loadProducts()) notice('Producto ' + (id ? 'actualizado' : 'creado') + '. Se mantiene el filtro seleccionado.');
    } catch (error) { $('form-error').textContent = failure(error); }
    finally { setBusy(false); }
});
$('confirm-delete').addEventListener('click', async () => {
    if (mutationBusy || pendingDelete === null) return;
    setBusy(true);
    try {
        await api('/api/products/' + pendingDelete, {method: 'DELETE'});
        pendingDelete = null;
        $('confirmation').close();
        if (await loadProducts()) notice('Producto eliminado correctamente.');
    } catch (error) { $('delete-error').textContent = failure(error); }
    finally { setBusy(false); }
});
document.querySelectorAll('[data-close]').forEach(button => button.addEventListener('click', () => $(button.dataset.close).close()));
document.querySelectorAll('dialog').forEach(dialog => dialog.addEventListener('cancel', event => { if (mutationBusy) event.preventDefault(); }));
$('new-product').addEventListener('click', () => openEditor());
$('mode').addEventListener('change', () => {
    $('available-filter').setAttribute('aria-pressed', String($('mode').value === 'available'));
    $('max-price-filter').setAttribute('aria-pressed', String($('mode').value === 'price'));
    $('category-filter').hidden = $('mode').value !== 'category';
    $('price-filter').hidden = $('mode').value !== 'price';
    $('max-price').required = $('mode').value === 'price';
    $('filter-category').required = $('mode').value === 'category';
    $('max-price').disabled = $('mode').value !== 'price';
    $('filter-category').disabled = $('mode').value !== 'category';
});
$('filters').addEventListener('submit', event => { event.preventDefault(); notice(''); loadProducts(); });
$('reset-filters').addEventListener('click', async () => {
    // No llamar "reset" a un control: ocultaría el método reset() del formulario.
    $('filters').reset();
    $('mode').value = 'all';
    $('filter-category').value = '';
    $('max-price').value = '';
    $('mode').dispatchEvent(new Event('change'));
    notice('');
    if (await loadProducts()) notice('Filtros borrados. Mostrando todo el catálogo.');
});
$('available-filter').addEventListener('click', () => {
    $('mode').value = 'available';
    $('mode').dispatchEvent(new Event('change'));
    notice('');
    loadProducts();
});
$('max-price-filter').addEventListener('click', () => {
    $('mode').value = 'price';
    $('mode').dispatchEvent(new Event('change'));
    notice('Introduce el precio máximo y pulsa Aplicar filtro.');
    $('max-price').focus();
});
$('mode').dispatchEvent(new Event('change'));
loadCategories().catch(error => notice(failure(error), true));
loadProducts();

