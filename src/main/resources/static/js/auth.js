document.addEventListener('DOMContentLoaded', async () => {
  const user = await App.currentUser();
  if (user) location.href = destinoSeguro(new URLSearchParams(location.search).get('next'));

  const login = document.getElementById('loginForm');
  if (login) login.addEventListener('submit', async e => {
    e.preventDefault(); showMessage('');
    try {
      const u = await App.request('/api/auth/login',{method:'POST',body:JSON.stringify({correo:correo.value.trim(),contrasena:contrasena.value})});
      if (!u.token) throw new Error('El servidor no devolvió un token de sesión.');
      sessionStorage.setItem('authToken', u.token);
      const next = new URLSearchParams(location.search).get('next');
      location.href = destinoSeguro(next);
    } catch(err){ showMessage(err.message,true); }
  });

  const register = document.getElementById('registerForm');
  if (register) register.addEventListener('submit', async e => {
    e.preventDefault(); showMessage('');
    if (contrasena.value !== confirmar.value) return showMessage('Las contraseñas no coinciden.',true);
    try {
      const u = await App.request('/api/auth/register',{method:'POST',body:JSON.stringify({nombre:nombre.value.trim(),correo:correo.value.trim(),contrasena:contrasena.value,aceptaTerminos:terminos.checked})});
      if (!u.token) throw new Error('El servidor no devolvió un token de sesión.');
      sessionStorage.setItem('authToken', u.token);
      location.href = destinoSeguro(new URLSearchParams(location.search).get('next'));
    } catch(err){ showMessage(err.message,true); }
  });
});
// Solo se aceptan rutas internas del sitio; por defecto, el panel del rol.
function destinoSeguro(next){return next && /^\/(?![\/\\])/.test(next) ? next : '/panel.html';}
function showMessage(text,error=false){const el=document.getElementById('message');if(!el)return;if(!text){el.classList.add('hidden');return;}el.textContent=text;el.className='form-message '+(error?'error':'success');}
