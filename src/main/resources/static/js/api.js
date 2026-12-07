window.App = (() => {
  async function request(url, options = {}) {
    const headers = {...(options.headers || {})};
    const path = new URL(url, window.location.origin).pathname;
    const publicAuthEndpoint = path === '/api/auth/login' || path === '/api/auth/register';
    const token = sessionStorage.getItem('authToken');
    if (token && !publicAuthEndpoint && !headers.Authorization) {
      headers.Authorization = `Bearer ${token}`;
    }
    if (options.body && !(options.body instanceof FormData)) headers['Content-Type'] = 'application/json';
    const res = await fetch(url, {...options, headers});
    if (res.status === 204) return null;
    const type = res.headers.get('content-type') || '';
    const data = type.includes('application/json') ? await res.json() : await res.text();
    if (!res.ok) throw new Error(data?.error || data?.message || `Error ${res.status}`);
    return data;
  }
  async function requestPdf(url) {
    const headers = {Accept: 'application/pdf'};
    const token = sessionStorage.getItem('authToken');
    if (token) headers.Authorization = `Bearer ${token}`;
    const res = await fetch(url, {headers});
    const type = (res.headers.get('content-type') || '').toLowerCase();
    if (!res.ok) {
      const data = type.includes('application/json') || type.includes('+json')
        ? await res.json()
        : await res.text();
      throw new Error(data?.error || data?.message || `Error ${res.status}`);
    }
    if (!type.includes('application/pdf')) throw new Error('La respuesta no es un documento PDF.');
    const blob = await res.blob();
    if (!blob.size || await blob.slice(0, 5).text() !== '%PDF-') {
      throw new Error('El documento PDF recibido está vacío o no es válido.');
    }
    return blob;
  }
  function toast(message) {
    const old = document.querySelector('.toast'); if (old) old.remove();
    const el = document.createElement('div'); el.className = 'toast'; el.textContent = message;
    document.body.appendChild(el); setTimeout(() => el.remove(), 3200);
  }
  async function currentUser() {
    try { return await request('/api/auth/me'); } catch { return null; }
  }
  function firstTranslation(p) { return p?.traducciones?.[0]?.traduccion || 'Sin traducción'; }
  function escapeHtml(s='') { return String(s).replace(/[&<>'"]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;',"'":'&#039;','"':'&quot;'}[c])); }
  async function setupNav() {
    const user = await currentUser();
    document.querySelectorAll('[data-user-only]').forEach(el => el.classList.toggle('hidden', !user));
    document.querySelectorAll('[data-guest-only]').forEach(el => el.classList.toggle('hidden', !!user));
    document.querySelectorAll('[data-admin-only]').forEach(el => el.classList.toggle('hidden', !['EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO'].includes(user?.rol)));
    document.querySelectorAll('[data-super-user-only]').forEach(el => el.classList.toggle('hidden', user?.rol !== 'SUPER_USUARIO'));
    // Funciones personales (favoritos e historial): exclusivas del rol USUARIO.
    document.querySelectorAll('[data-usuario-only]').forEach(el => el.classList.toggle('hidden', user?.rol !== 'USUARIO'));
    document.querySelectorAll('[data-reportes-only]').forEach(el => el.classList.toggle('hidden', user?.rol !== 'USUARIO'));
    document.querySelectorAll('[data-user-name]').forEach(el => el.textContent = user?.nombre || 'Perfil');
    document.querySelectorAll('[data-logout]').forEach(el => el.onclick = async () => {
      // El servidor revoca el token; aunque falle (token vencido), la sesion local se cierra.
      try { await request('/api/auth/logout',{method:'POST'}); } catch { /* sesion ya invalida */ }
      sessionStorage.removeItem('authToken');
      location.href='/login.html';
    });
    return user;
  }
  return {request, requestPdf, toast, currentUser, firstTranslation, escapeHtml, setupNav};
})();
