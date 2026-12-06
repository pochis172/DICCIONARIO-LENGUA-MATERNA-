// Portada publica: presenta el programa sin exponer modulos privados.
// Con sesion activa, los accesos llevan directamente al panel y al diccionario.
document.addEventListener('DOMContentLoaded', async () => {
  const toggle = document.getElementById('menuToggle');
  const menu = document.getElementById('menuPrincipal');

  toggle.addEventListener('click', () => {
    const abierto = menu.classList.toggle('abierto');
    toggle.setAttribute('aria-expanded', String(abierto));
    toggle.setAttribute('aria-label', abierto ? 'Cerrar menú' : 'Abrir menú');
  });
  menu.querySelectorAll('a').forEach(enlace => enlace.addEventListener('click', () => {
    menu.classList.remove('abierto');
    toggle.setAttribute('aria-expanded', 'false');
  }));

  // Resalta la seccion visible en el menu.
  const enlaces = [...menu.querySelectorAll('a[href^="#"]')];
  if ('IntersectionObserver' in window) {
    const observador = new IntersectionObserver(entradas => {
      entradas.filter(e => e.isIntersecting).forEach(e => {
        enlaces.forEach(a => a.classList.toggle('activo', a.getAttribute('href') === `#${e.target.id}`));
      });
    }, {rootMargin: '-45% 0px -50% 0px'});
    enlaces.forEach(a => {
      const seccion = document.querySelector(a.getAttribute('href'));
      if (seccion) observador.observe(seccion);
    });
  }

  // Solo se consulta la sesion si existe un token guardado.
  if (!sessionStorage.getItem('authToken')) return;
  const usuario = await App.currentUser();
  if (!usuario) return;

  const sesion = document.getElementById('botonSesion');
  sesion.textContent = 'Ir a mi panel';
  sesion.href = '/panel.html';
  document.querySelectorAll('#explorarDiccionario, [data-destino-diccionario]')
    .forEach(a => { a.href = '/diccionario.html'; });
  document.querySelectorAll('#conocerPueblos, [data-destino-pueblos]')
    .forEach(a => { a.href = '/diccionario.html#territorio'; });
  const nota = document.getElementById('notaAcceso');
  nota.textContent = `Has iniciado sesión como ${usuario.nombre}.`;
});
