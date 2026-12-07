// =====================================================================
// PANELES POR ROL
// Karen (USUARIO), Vanessa (EDITOR), Kevin (ADMINISTRADOR) y
// Alexis (SUPER_USUARIO). Cada rol ve su propio menu, su propio tablero
// y sus secciones. El menu solo organiza la navegacion: cada permiso se
// verifica en el backend (401 sin sesion, 403 sin permiso).
// Todas las cifras provienen de la base de datos; sin datos se muestra 0
// o un estado vacio.
// =====================================================================

const ROL_NOMBRE = {
  USUARIO: 'Usuario',
  EDITOR: 'Editor',
  ADMINISTRADOR: 'Administrador',
  SUPER_USUARIO: 'Super Usuario'
};

const ROL_DESCRIPCION = {
  USUARIO: 'Explora y consulta el Diccionario de Lenguas Maternas de Colombia, conoce palabras, significados y la riqueza cultural de nuestros pueblos.',
  EDITOR: 'Consulta el diccionario y gestiona el contenido de las lenguas maternas: crea, edita y enriquece palabras, fichas culturales y datos de pueblos y territorios, para su revisión y publicación.',
  ADMINISTRADOR: 'Gestiona los usuarios autorizados, los catálogos, las aprobaciones y la seguridad del Diccionario de Lenguas Maternas.',
  SUPER_USUARIO: 'Tienes el control total del sistema. Gestiona, aprueba, publica y supervisa el contenido del Diccionario de Lenguas Maternas de Colombia.'
};

// Iconos de linea (dibujo propio, trazo 24x24).
const ICONOS = {
  inicio: 'M3 11 12 4l9 7M5 10v10h5v-6h4v6h5V10',
  libro: 'M3 5h6a3 3 0 0 1 3 3v12a2.5 2.5 0 0 0-2.5-2.5H3zM21 5h-6a3 3 0 0 0-3 3v12a2.5 2.5 0 0 1 2.5-2.5H21zM6 9h3M6 12h3M15 9h3M15 12h3',
  buscar: 'M11 4a7 7 0 1 1 0 14 7 7 0 0 1 0-14zM20 20l-4-4',
  audifonos: 'M4 15v-3a8 8 0 0 1 16 0v3M4 15h3v5H5a1 1 0 0 1-1-1zM20 15h-3v5h2a1 1 0 0 0 1-1z',
  altavoz: 'M4 9h4l5-4v14l-5-4H4zM16 9a4 4 0 0 1 0 6M19 6a8 8 0 0 1 0 12',
  personas: 'M9 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM3 20a6 6 0 0 1 12 0M16 11a2.5 2.5 0 1 0 0-5M17 14a5 5 0 0 1 4 6',
  hoja: 'M5 19C5 10 11 5 20 5c0 9-5 15-14 15zM5 19l8-8M9 15h4M11 13V9',
  perfil: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4 21a8 8 0 0 1 16 0',
  engranaje: 'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9 7 7M17 17l2.1 2.1M4.9 19.1 7 17M17 7l2.1-2.1',
  salir: 'M10 4H5v16h5M15 8l4 4-4 4M19 12H9',
  lapiz: 'M4 20h4L19 9l-4-4L4 16zM14 6l4 4',
  texto: 'M2 18 6.5 6 11 18M3.7 14h5.6M15 10.5a3 3 0 0 1 6 1V18M21 14.5c-4 0-6 .8-6 2s1 1.5 2 1.5c2 0 4-1 4-3.5',
  capas: 'M12 3 2 8l10 5 10-5zM2 12.5l10 5 10-5M2 17l10 5 10-5',
  globo: 'M12 3a9 9 0 1 1 0 18 9 9 0 0 1 0-18zM3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18',
  pin: 'M12 21s-7-6.5-7-12a7 7 0 0 1 14 0c0 5.5-7 12-7 12zM12 11.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5z',
  aprobar: 'M4 4h16v16H4zM8 12l3 3 5-6',
  reloj: 'M12 3a9 9 0 1 1 0 18 9 9 0 0 1 0-18zM12 7v5l3 2',
  barras: 'M5 20v-7M11 20V5M17 20V10M3 20h18',
  escudo: 'M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6zM9 12l2 2 4-4',
  datos: 'M4 6c0-1.7 3.6-3 8-3s8 1.3 8 3-3.6 3-8 3-8-1.3-8-3zM4 6v12c0 1.7 3.6 3 8 3s8-1.3 8-3V6M4 12c0 1.7 3.6 3 8 3s8-1.3 8-3',
  documento: 'M6 3h9l4 4v14H6zM14 3v5h5M9 13h7M9 17h7',
  imagen: 'M3 5h18v14H3zM3 16l5-5 4 4 3-3 6 6M15 9.5h.01',
  enviar: 'M21 3 3 10l7 3 3 7zM10 13 21 3',
  corona: 'M3 8l4.5 4L12 5l4.5 7L21 8l-2 11H5z',
  traducir: 'M3 5h9M7.5 3v2M5 11c3-1 5-3.5 5.5-6M5.5 7c1 2 3 3.5 5 4M12 21l4.5-10 4.5 10M13.5 17.5h6',
  usuarioClave: 'M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21a7 7 0 0 1 11.5-5.4M15 18l2 2 4-4',
  flujo: 'M4 8h14l-3-3M20 16H6l3 3',
  nube: 'M7 18a5 5 0 1 1 1-9.9A6 6 0 0 1 19.5 9 4.5 4.5 0 0 1 18 18zM12 11v7M9 14l3-3 3 3',
  corazon: 'M12 20s-8-5-8-11a4.5 4.5 0 0 1 8-2.8A4.5 4.5 0 0 1 20 9c0 6-8 11-8 11z',
  candado: 'M6 11h12v10H6zM8 11V8a4 4 0 0 1 8 0v3M12 15v2',
  mas: 'M12 5v14M5 12h14',
  chevron: 'm9 6 6 6-6 6',
  campana: 'M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 20a2 2 0 0 0 4 0',
  exito: 'M12 3a9 9 0 1 1 0 18 9 9 0 0 1 0-18zM8 12l3 3 5-6',
  equis: 'M6 6l12 12M18 6 6 18',
  papelera: 'M4 7h16M10 7V4h4v3M6 7l1 13h10l1-13M10 11v6M14 11v6'
};
const icono = (nombre, clase = '') =>
  `<svg class="ico ${clase}" viewBox="0 0 24 24" aria-hidden="true"><path d="${ICONOS[nombre] || ICONOS.documento}"/></svg>`;

// Menus por rol (fieles a los disenos de referencia).
// g = titulo de grupo, s = seccion interna, h = otro modulo, sub = submenu,
// sep = separador, insignia = contador del resumen, salir = cierre de sesion.
// Modulos de consulta comunes a los cuatro roles (cada uno con ruta propia).
const MODULOS_COMUNES = [
  {t: 'Palabras', i: 'texto', s: 'palabras'},
  {t: 'Lenguas', i: 'globo', s: 'lenguas'},
  {t: 'Categorías', i: 'capas', s: 'categorias'},
  {t: 'Traducciones', i: 'traducir', s: 'traducciones'},
  {t: 'Pueblos y territorios', i: 'personas', s: 'pueblos'},
  {t: 'Regiones', i: 'pin', s: 'regiones'},
  {t: 'Territorio', i: 'datos', s: 'territorio'},
  {t: 'Fichas culturales', i: 'hoja', s: 'fichas'}
];

const MENUS = {
  USUARIO: [
    {t: 'Inicio', i: 'inicio', s: 'inicio'},
    {g: 'Explorar'},
    ...MODULOS_COMUNES,
    {sep: true},
    {g: 'Mi espacio'},
    {t: 'Descargar fichas PDF', i: 'documento', s: 'pdf'},
    {t: 'Favoritos', i: 'corazon', s: 'favoritos'},
    {t: 'Historial', i: 'reloj', s: 'historial'},
    {t: 'Mi perfil', i: 'perfil', s: 'perfil'}
  ],
  EDITOR: [
    {t: 'Inicio', i: 'inicio', s: 'inicio'},
    {g: 'Explorar'},
    ...MODULOS_COMUNES,
    {sep: true},
    {t: 'Edición de contenido', i: 'lapiz', abierto: true, sub: [
      {t: 'Nueva palabra', s: 'palabras/nueva'},
      {t: 'Gestionar pueblos', s: 'propuestas/pueblo'},
      {t: 'Gestionar territorios', s: 'propuestas/territorio'},
      {t: 'Borradores', s: 'borradores'},
      {t: 'Enviar a revisión', s: 'revision'}
    ]},
    {sep: true},
    {t: 'Mi perfil', i: 'perfil', s: 'perfil'}
  ],
  ADMINISTRADOR: [
    {t: 'Dashboard', i: 'inicio', s: 'inicio'},
    {g: 'Administración'},
    {t: 'Usuarios', i: 'personas', s: 'cuentas'},
    {t: 'Roles y permisos', i: 'escudo', s: 'permisos'},
    {t: 'Configuración del sistema', i: 'engranaje', s: 'operativa'},
    {sep: true},
    {g: 'Contenido'},
    ...MODULOS_COMUNES,
    {t: 'Imágenes', i: 'imagen', s: 'catalogos/imagenes'},
    {t: 'Aprobaciones', i: 'flujo', s: 'aprobaciones', insignia: 'solicitudes'},
    {sep: true},
    {g: 'Seguridad y control'},
    {t: 'Auditoría y registros', i: 'documento', s: 'auditoria'},
    {t: 'Seguridad', i: 'escudo', s: 'seguridad'},
    {t: 'Mi perfil', i: 'perfil', s: 'perfil'}
  ],
  SUPER_USUARIO: [
    {t: 'Panel principal', i: 'inicio', s: 'inicio'},
    {t: 'Catálogos', i: 'capas', abierto: true, sub: MODULOS_COMUNES.map(({t, s}) => ({t, s}))},
    {t: 'Imágenes', i: 'imagen', s: 'catalogos/imagenes'},
    {t: 'Aprobaciones', i: 'aprobar', s: 'aprobaciones', insignia: 'solicitudes', destacado: true},
    {t: 'Usuarios y permisos', i: 'personas', s: 'usuarios'},
    {t: 'Auditoría del sistema', i: 'reloj', s: 'auditoria-sistema'},
    {t: 'Reportes', i: 'barras', s: 'reportes'},
    {t: 'Configuración', i: 'engranaje', s: 'sistema'},
    {t: 'Seguridad', i: 'escudo', s: 'seguridad'},
    {t: 'Respaldos', i: 'datos', s: 'respaldos'},
    {t: 'Mi perfil', i: 'perfil', s: 'perfil'}
  ]
};

const TODOS = ['USUARIO', 'EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO'];
// Secciones internas y roles que pueden abrirlas (el backend vuelve a validarlo).
const SECCIONES = {
  inicio: {roles: TODOS, render: renderInicio},
  palabras: {roles: TODOS, render: renderPalabras},
  lenguas: {roles: TODOS, render: renderLenguas},
  categorias: {roles: TODOS, render: renderCategorias},
  traducciones: {roles: TODOS, render: renderTraducciones},
  pueblos: {roles: TODOS, render: renderPueblos},
  regiones: {roles: TODOS, render: renderRegiones},
  territorio: {roles: TODOS, render: renderTerritorio},
  fichas: {roles: TODOS, render: renderFichas},
  perfil: {roles: TODOS, render: renderPerfil},
  pdf: {roles: ['USUARIO'], render: renderPdf},
  favoritos: {roles: ['USUARIO'], render: renderFavoritos},
  historial: {roles: ['USUARIO'], render: renderHistorial},
  propuestas: {roles: ['EDITOR', 'SUPER_USUARIO'], render: renderPropuestas},
  borradores: {roles: ['EDITOR', 'SUPER_USUARIO'], render: (c, sub) => renderBorradores(c, ESTADOS_EDITORIALES.includes(String(sub || '').toUpperCase()) ? String(sub).toUpperCase() : '')},
  revision: {roles: ['EDITOR', 'SUPER_USUARIO'], render: c => renderBorradores(c, 'ENVIABLES')},
  aprobaciones: {roles: ['ADMINISTRADOR', 'SUPER_USUARIO'], render: renderAprobaciones},
  usuarios: {roles: ['SUPER_USUARIO'], render: renderUsuariosPermisos},
  cuentas: {roles: ['ADMINISTRADOR', 'SUPER_USUARIO'], render: c => renderCuentas(c, true)},
  permisos: {roles: ['ADMINISTRADOR', 'SUPER_USUARIO'], render: renderPermisos},
  operativa: {roles: ['ADMINISTRADOR', 'SUPER_USUARIO'], render: renderOperativa},
  catalogos: {roles: ['ADMINISTRADOR', 'SUPER_USUARIO'], render: renderCatalogos},
  auditoria: {roles: ['ADMINISTRADOR'], render: renderAuditoria},
  'auditoria-sistema': {roles: ['SUPER_USUARIO'], render: renderAuditoriaSistema},
  seguridad: {roles: ['ADMINISTRADOR', 'SUPER_USUARIO'], render: renderSeguridad},
  sistema: {roles: ['SUPER_USUARIO'], render: renderSistema},
  respaldos: {roles: ['SUPER_USUARIO'], render: renderRespaldos},
  reportes: {roles: ['SUPER_USUARIO'], render: renderReportes}
};

const ESTADOS_EDITORIALES = ['BORRADOR', 'EN_REVISION', 'RECHAZADA', 'PUBLICADA'];
// Los cinco indicadores generales: iguales para los cuatro roles (GET /api/panel/resumen).
const INDICADORES_GENERALES = [
  ['usuarios', 'Usuarios', 'personas', 'verde'],
  ['palabrasPublicadas', 'Palabras publicadas', 'libro', 'amarillo'],
  ['lenguas', 'Lenguas', 'globo', 'azul'],
  ['pueblosComunidades', 'Pueblos y comunidades', 'personas', 'rosa'],
  ['departamentos', 'Departamentos', 'pin', 'lila']
];
let usuario = null;
let resumenActual = null;
const h = valor => App.escapeHtml(valor ?? '');
const fecha = valor => valor ? new Date(valor).toLocaleString('es-CO', {dateStyle: 'medium', timeStyle: 'short'}) : '—';
const estadoChip = estado => `<span class="estado estado-${h(estado)}">${h(String(estado || '').replace('_', ' '))}</span>`;
const vacio = texto => `<div class="vacio">${h(texto)}</div>`;
const esAdministrativo = () => ['ADMINISTRADOR', 'SUPER_USUARIO'].includes(usuario.rol);

function hace(valor) {
  if (!valor) return '—';
  const minutos = Math.round((Date.now() - new Date(valor).getTime()) / 60000);
  if (minutos < 1) return 'hace un momento';
  if (minutos < 60) return `hace ${minutos} min`;
  const horas = Math.round(minutos / 60);
  if (horas < 24) return `hace ${horas} ${horas === 1 ? 'hora' : 'horas'}`;
  const dias = Math.round(horas / 24);
  return dias < 7 ? `hace ${dias} ${dias === 1 ? 'día' : 'días'}` : fecha(valor);
}

document.addEventListener('DOMContentLoaded', async () => {
  usuario = await App.setupNav();
  if (!usuario) {
    location.href = '/login.html?next=/panel.html';
    return;
  }
  if (!MENUS[usuario.rol]) {
    document.getElementById('contenido').innerHTML = vacio('Tu cuenta no tiene un rol reconocido. Contacta al administrador.');
    return;
  }

  document.body.dataset.rol = usuario.rol;
  document.getElementById('nombreUsuario').textContent = usuario.nombre;
  document.getElementById('rolUsuario').innerHTML = (usuario.rol === 'SUPER_USUARIO' ? icono('corona') : '') + h(ROL_NOMBRE[usuario.rol]);
  document.getElementById('avatarIniciales').innerHTML = icono('perfil');
  // El buscador del encabezado aparece en el panel del administrador (diseno de Kevin).
  document.getElementById('barraBusqueda').classList.toggle('hidden', usuario.rol !== 'ADMINISTRADOR');

  construirMenu();
  enlazarCabecera();
  window.addEventListener('hashchange', abrirSeccion);
  await Promise.all([abrirSeccion(), actualizarAvisos()]);
});

function enlaceMenu(item, clase) {
  const destino = item.s ? `#${item.s}` : item.h;
  const atributos = item.s ? ` data-seccion="${h(item.s)}"` : '';
  const insignia = item.insignia ? `<span class="menu-insignia hidden" data-insignia="${h(item.insignia)}"></span>` : '';
  return `<a class="${clase}${item.destacado ? ' menu-destacado' : ''}" href="${h(destino)}"${atributos}>${item.i ? icono(item.i) : ''}<span>${h(item.t)}</span>${insignia}</a>`;
}

function construirMenu() {
  const menu = document.getElementById('menuRol');
  menu.innerHTML = MENUS[usuario.rol].map(item => {
    if (item.sep) return '<hr class="menu-separador">';
    if (item.g) return `<p class="menu-grupo">${h(item.g)}</p>`;
    if (item.salir) return `<button class="menu-item" type="button" data-logout>${icono(item.i)}<span>${h(item.t)}</span></button>`;
    if (item.sub) return `<details class="menu-desplegable"${item.abierto ? ' open' : ''}>
        <summary class="menu-item">${icono(item.i)}<span>${h(item.t)}</span>${icono('chevron', 'flecha')}</summary>
        <div class="submenu">${item.sub.map(s => enlaceMenu(s, 'submenu-item')).join('')}</div>
      </details>`;
    return enlaceMenu(item, 'menu-item');
  }).join('');
  // El boton de cierre de sesion del menu se crea despues de setupNav: se enlaza aqui.
  menu.querySelectorAll('[data-logout]').forEach(boton => {
    boton.onclick = () => document.querySelector('#menuUsuario [data-logout]').click();
  });
  menu.addEventListener('click', event => {
    if (event.target.closest('a')) cerrarMenuMovil();
  });
}

function enlazarCabecera() {
  const boton = document.getElementById('barraMenu');
  boton.addEventListener('click', () => {
    const abierto = document.body.classList.toggle('menu-abierto');
    boton.setAttribute('aria-expanded', String(abierto));
  });
  document.getElementById('lateralFondo').addEventListener('click', cerrarMenuMovil);
  document.getElementById('barraBusqueda').addEventListener('submit', event => {
    event.preventDefault();
    buscarEnDiccionario(document.getElementById('barraBusquedaTexto').value);
  });

  // Desplegables del encabezado (notificaciones y menu de la cuenta).
  const desplegables = [['botonNotificaciones', 'panelNotificaciones'], ['botonUsuario', 'menuUsuario']];
  const cerrarTodos = excepto => desplegables.forEach(([b, p]) => {
    if (b === excepto) return;
    document.getElementById(p).classList.add('hidden');
    document.getElementById(b).setAttribute('aria-expanded', 'false');
  });
  desplegables.forEach(([b, p]) => document.getElementById(b).addEventListener('click', event => {
    event.stopPropagation();
    cerrarTodos(b);
    const abierto = document.getElementById(p).classList.toggle('hidden') === false;
    document.getElementById(b).setAttribute('aria-expanded', String(abierto));
  }));
  document.addEventListener('click', event => { if (!event.target.closest('.desplegable')) cerrarTodos(); });
  document.addEventListener('keydown', event => { if (event.key === 'Escape') cerrarTodos(); });

  const dialogo = document.getElementById('dialogo');
  document.getElementById('dialogoCerrar').addEventListener('click', () => dialogo.close());
}

function buscarEnDiccionario(texto) {
  const limpio = String(texto || '').trim();
  location.hash = limpio ? `palabras/q=${encodeURIComponent(limpio)}` : 'palabras';
}

function cerrarMenuMovil() {
  document.body.classList.remove('menu-abierto');
  document.getElementById('barraMenu').setAttribute('aria-expanded', 'false');
}

let turnoNavegacion = 0;
async function abrirSeccion() {
  const ruta = location.hash.replace(/^#/, '') || 'inicio';
  const [nombre, sub] = ruta.split('/');
  const seccion = SECCIONES[nombre] && SECCIONES[nombre].roles.includes(usuario.rol) ? nombre : 'inicio';
  const rutaActiva = seccion === nombre ? ruta : 'inicio';

  const enlaces = [...document.querySelectorAll('[data-seccion]')];
  enlaces.forEach(a => a.classList.remove('activo'));
  const activo = enlaces.find(a => a.dataset.seccion === rutaActiva) || enlaces.find(a => a.dataset.seccion === seccion);
  if (activo) {
    activo.classList.add('activo');
    activo.closest('details')?.setAttribute('open', '');
  }

  const dialogoAbierto = document.getElementById('dialogo');
  if (dialogoAbierto.open) dialogoAbierto.close();
  document.getElementById('menuUsuario').classList.add('hidden');
  document.getElementById('botonUsuario').setAttribute('aria-expanded', 'false');
  // Cada navegación dibuja en su propio contenedor: si el usuario cambia de
  // sección mientras otra aún carga, la carga anterior queda en un nodo
  // separado y ya no puede sobrescribir la sección elegida.
  const turno = ++turnoNavegacion;
  const contenido = document.getElementById('contenido');
  const lienzo = document.createElement('div');
  lienzo.className = 'seccion-panel';
  lienzo.innerHTML = vacio('Cargando…');
  contenido.replaceChildren(lienzo);
  try {
    await SECCIONES[seccion].render(lienzo, sub);
  } catch (error) {
    if (turno === turnoNavegacion) lienzo.innerHTML = vacio(`No se pudo cargar esta sección: ${error.message}`);
  }
  if (turno !== turnoNavegacion) return;
  contenido.focus({preventScroll: true});
  window.scrollTo({top: 0});
}

function mostrarDialogo(titulo, html) {
  document.getElementById('dialogoTitulo').textContent = titulo;
  document.getElementById('dialogoCuerpo').innerHTML = html;
  document.getElementById('dialogo').showModal();
}

// Confirmacion de acciones delicadas (por ejemplo, desactivar una cuenta).
function confirmar({titulo, texto, boton = 'Confirmar', peligro = true}) {
  return new Promise(resolver => {
    const dialogo = document.createElement('dialog');
    dialogo.className = 'dialogo-confirmar';
    dialogo.innerHTML = `
      <button type="button" class="dialogo-x" data-respuesta="no" aria-label="Cancelar">${icono('equis')}</button>
      <span class="confirmar-icono ${peligro ? 'peligro' : ''}">${icono(peligro ? 'papelera' : 'exito')}</span>
      <h2>${h(titulo)}</h2><p>${h(texto)}</p>
      <div class="confirmar-acciones">
        <button type="button" class="boton boton-gris" data-respuesta="no">Cancelar</button>
        <button type="button" class="boton ${peligro ? 'boton-rojo' : 'boton-principal'}" data-respuesta="si">${h(boton)}</button>
      </div>`;
    document.body.appendChild(dialogo);
    const cerrar = respuesta => { dialogo.close(); dialogo.remove(); resolver(respuesta); };
    dialogo.addEventListener('click', event => {
      const opcion = event.target.closest('[data-respuesta]');
      if (opcion) cerrar(opcion.dataset.respuesta === 'si');
    });
    dialogo.addEventListener('cancel', event => { event.preventDefault(); cerrar(false); });
    dialogo.showModal();
  });
}

// Pide observaciones obligatorias (rechazos) y devuelve el texto o null.
function pedirObservaciones(titulo) {
  return new Promise(resolver => {
    mostrarDialogo(titulo, `
      <form class="formulario" id="formObservaciones">
        <div class="campo"><label for="textoObservaciones">Observaciones (obligatorias)</label>
          <textarea id="textoObservaciones" required maxlength="2000"></textarea></div>
        <div class="acciones"><button class="boton boton-rojo" type="submit">Rechazar</button>
          <button class="boton boton-borde" type="button" id="cancelarObservaciones">Cancelar</button></div>
      </form>`);
    const dialogo = document.getElementById('dialogo');
    let respuesta = null;
    document.getElementById('formObservaciones').addEventListener('submit', event => {
      event.preventDefault();
      respuesta = document.getElementById('textoObservaciones').value.trim() || null;
      if (respuesta) dialogo.close();
    });
    document.getElementById('cancelarObservaciones').addEventListener('click', () => dialogo.close());
    dialogo.addEventListener('close', () => resolver(respuesta), {once: true});
  });
}

function encabezado(titulo, descripcion, acciones = '') {
  return `<div class="titulo-seccion"><div><h1>${h(titulo)}</h1>${descripcion ? `<p>${h(descripcion)}</p>` : ''}</div>${acciones}</div>`;
}

function datosFormulario(form) {
  const datos = {};
  new FormData(form).forEach((valor, clave) => {
    const limpio = typeof valor === 'string' ? valor.trim() : valor;
    datos[clave] = limpio === '' ? null : limpio;
  });
  return datos;
}

// =====================================================================
// RESUMEN, INSIGNIAS Y NOTIFICACIONES (datos reales del backend)
// =====================================================================

async function cargarResumen() {
  const resumen = await App.request('/api/panel/resumen');
  resumen.solicitudes = (resumen.pendientesRevision || 0) + (resumen.propuestasPendientes || 0) + (resumen.sugerenciasPendientes || 0);
  resumenActual = resumen;
  return resumen;
}

async function actualizarAvisos() {
  let resumen;
  try {
    resumen = resumenActual || await cargarResumen();
  } catch {
    return;
  }
  document.querySelectorAll('[data-insignia]').forEach(el => {
    const valor = resumen[el.dataset.insignia] || 0;
    el.textContent = valor;
    el.classList.toggle('hidden', !valor);
  });

  const avisos = [];
  if (esAdministrativo()) {
    if (resumen.pendientesRevision) avisos.push([resumen.pendientesRevision, 'contenidos esperan revisión', '#aprobaciones']);
    if (resumen.propuestasPendientes) avisos.push([resumen.propuestasPendientes, 'propuestas territoriales pendientes', '#aprobaciones']);
    if (resumen.sugerenciasPendientes) avisos.push([resumen.sugerenciasPendientes, 'sugerencias por moderar', '/admin.html#sugerencias']);
    if (resumen.cuentasInactivas) avisos.push([resumen.cuentasInactivas, 'cuentas inactivas', '#cuentas']);
  } else if (usuario.rol === 'EDITOR') {
    if (resumen.misRechazadas) avisos.push([resumen.misRechazadas, 'contenidos devueltos con observaciones', '#borradores']);
    if (resumen.misEnRevision) avisos.push([resumen.misEnRevision, 'contenidos en revisión', '#borradores']);
  }
  const urgentes = esAdministrativo() ? resumen.solicitudes : (resumen.misRechazadas || 0);
  const contador = document.getElementById('contadorNotificaciones');
  contador.textContent = urgentes > 99 ? '99+' : urgentes;
  contador.classList.toggle('hidden', !urgentes);
  document.getElementById('panelNotificaciones').innerHTML = `<h3>Notificaciones</h3>` + (avisos.length
    ? `<ul>${avisos.map(([n, texto, href]) => `<li><a href="${h(href)}"><strong>${h(n)}</strong> ${h(texto)}</a></li>`).join('')}</ul>`
    : '<p>No tienes notificaciones pendientes.</p>');
}

// =====================================================================
// INICIO (un tablero distinto por rol)
// =====================================================================

function heroe({texto, extra = '', variante = ''}) {
  const rol = ROL_NOMBRE[usuario.rol];
  const insignia = usuario.rol === 'EDITOR' ? `${icono('lapiz')}Rol: ${h(rol)}`
    : usuario.rol === 'SUPER_USUARIO' ? `${icono('corona')}${h(rol)}`
    : usuario.rol === 'USUARIO' ? `${icono('perfil')}${h(rol)}` : h(rol);
  return `
    <section class="heroe ${variante}">
      <div class="heroe-texto">
        <h1><span class="heroe-destello" aria-hidden="true"></span>¡Hola, <em>${h(usuario.nombre)}</em>!</h1>
        <span class="insignia-heroe">${insignia}</span>
        <p>${h(texto)}</p>
        ${extra}
      </div>
      <img class="heroe-canasto" src="/img/mochila-wayuu.jpg" alt="" loading="lazy" />
      ${variante === 'heroe-kevin' ? '<img class="heroe-colibri" src="/img/colibri.jpg" alt="" loading="lazy" />' : ''}
    </section>`;
}

function estadisticas(lista, resumen) {
  return `<section class="estadisticas-panel" aria-label="Estadísticas">${lista.map(([clave, titulo, ico, color, detalle]) => `
    <div class="estadistica-panel color-${color}">
      <span class="estadistica-icono">${icono(ico)}</span>
      <div><span>${h(titulo)}</span><strong>${h(resumen[clave] ?? 0)}</strong>${detalle ? `<small>${h(detalle(resumen))}</small>` : ''}</div>
    </div>`).join('')}</section>`;
}

function mosaico(lista, clase = '') {
  return `<div class="mosaico ${clase}" style="--columnas:${lista.length}">${lista.map(([ico, titulo, texto, href, color, insignia]) => `
    <a class="mosaico-item color-${color || 'verde'}" href="${h(href)}">
      <span class="mosaico-icono">${icono(ico)}</span>
      <span class="mosaico-texto"><strong>${h(titulo)}</strong>${texto ? `<small>${h(texto)}</small>` : ''}</span>
      ${insignia ? `<span class="mosaico-insignia">${h(insignia)}</span>` : ''}
    </a>`).join('')}</div>`;
}

// Accesos simples usados por secciones internas (por ejemplo, configuracion operativa).
function accesos(lista) {
  return `<div class="accesos">${lista.map(([simbolo, titulo, texto, href]) => `
    <a class="acceso" href="${h(href)}"><span class="icono" aria-hidden="true">${simbolo}</span>
      <strong>${h(titulo)}</strong><small>${h(texto)}</small></a>`).join('')}</div>`;
}

async function renderInicio(contenedor) {
  const resumen = await cargarResumen();
  actualizarAvisos();
  if (usuario.rol === 'USUARIO') return inicioUsuario(contenedor, resumen);
  if (usuario.rol === 'EDITOR') return inicioEditor(contenedor, resumen);
  if (usuario.rol === 'ADMINISTRADOR') return inicioAdministrador(contenedor, resumen);
  return inicioSuperUsuario(contenedor, resumen);
}

// ---------- Karen (USUARIO) ----------
async function inicioUsuario(contenedor, resumen) {
  const tarjetas = [
    ['traducir', 'Palabras y significados', 'Conoce palabras en lenguas maternas y su traducción.', '#palabras', 'amarillo', '/img/hojas-cafe.jpg'],
    ['personas', 'Pueblos y territorios', 'Descubre los pueblos y sus territorios en Colombia.', '#pueblos', 'rosa', '/img/rio-guapi.jpg'],
    ['hoja', 'Fichas culturales', 'Explora el contexto cultural documentado de cada palabra.', '#fichas', 'menta', '/img/maloca-mitu.jpg'],
    ['documento', 'Descargar fichas PDF', 'Genera la ficha en PDF de una palabra publicada.', '#pdf', 'verde', '/img/libro-abierto.jpg']
  ];
  contenedor.innerHTML = heroe({
    texto: ROL_DESCRIPCION.USUARIO,
    extra: `<form class="heroe-busqueda" id="busquedaInicio" role="search">
        <label class="sr-only" for="busquedaInicioTexto">Buscar en el diccionario</label>
        ${icono('buscar')}<input id="busquedaInicioTexto" placeholder="Busca una palabra, lengua o significado…" autocomplete="off" />
        <button type="submit">Buscar</button>
      </form>`
  }) + estadisticas(INDICADORES_GENERALES, resumen) + `
    <section class="tarjetas-karen" aria-label="Explora el diccionario" style="--columnas:${tarjetas.length}">
      ${tarjetas.map(([ico, titulo, texto, href, color, imagen]) => `
        <a class="tarjeta-karen color-${color}" href="${h(href)}">
          <span class="tarjeta-karen-icono">${icono(ico)}</span>
          <strong>${h(titulo)}</strong><small>${h(texto)}</small>
          <img src="${h(imagen)}" alt="" loading="lazy" />
        </a>`).join('')}
    </section>
    <section class="bloque mi-espacio">
      <h2>${icono('perfil')}Mi espacio</h2>
      <div class="mi-espacio-datos">
        ${[['misFavoritos', 'Mis favoritos', 'corazon', '#favoritos'],
           ['miHistorial', 'Mi historial', 'reloj', '#historial'],
           ['palabrasPublicadas', 'Palabras publicadas', 'libro', '#palabras'],
           ['lenguas', 'Lenguas', 'globo', '#lenguas'],
           ['pueblosComunidades', 'Pueblos y comunidades', 'personas', '#pueblos'],
           ['departamentos', 'Departamentos', 'pin', '#territorio']].map(([clave, titulo, ico, href]) => `
          <a href="${h(href)}">${icono(ico)}<span>${h(titulo)}</span><strong>${h(resumen[clave] ?? 0)}</strong></a>`).join('')}
      </div>
      <p class="nota">Las fichas en PDF se descargan desde «Descargar fichas PDF».</p>
    </section>`;
  document.getElementById('busquedaInicio').addEventListener('submit', event => {
    event.preventDefault();
    buscarEnDiccionario(document.getElementById('busquedaInicioTexto').value);
  });
}

// ---------- Vanessa (EDITOR) ----------
function listaEditorial(palabras, vaciaTexto, etiquetaFecha) {
  return palabras.length ? `<ul class="lista-editorial">${palabras.slice(0, 4).map(p => `
    <li>${icono('libro')}<div><strong>${h(p.espanol)}${p.lengua ? ` – ${h(p.lengua)}` : ''}</strong>
      <small>${h(etiquetaFecha)}: ${fecha(p.fechaModificacion)}</small></div>${estadoChip(p.estado)}</li>`).join('')}</ul>`
    : vacio(vaciaTexto);
}

async function inicioEditor(contenedor, resumen) {
  const mias = await App.request('/api/editorial/palabras');
  const borradores = mias.filter(p => p.estado === 'BORRADOR' || p.estado === 'RECHAZADA');
  const enRevision = mias.filter(p => p.estado === 'EN_REVISION');
  contenedor.innerHTML = heroe({texto: ROL_DESCRIPCION.EDITOR}) + `
    <div class="rejilla-editor">
      <div class="columna-principal">
        ${estadisticas(INDICADORES_GENERALES, resumen)}
        <section class="acciones-edicion">
          <h2 class="titulo-linea">${icono('lapiz')}Acciones de edición</h2>
          ${mosaico([
            ['texto', 'Crear palabra', 'Registra nuevas palabras y significados.', '#palabras/nueva', 'verde'],
            ['lapiz', 'Editar contenido', 'Actualiza palabras, traducciones y descripciones.', '#palabras', 'amarillo']
          ], 'mosaico-grande')}
          ${mosaico([
            ['imagen', 'Editar fichas culturales', 'Actualiza información, imágenes y saberes.', '#fichas', 'verde'],
            ['personas', 'Gestionar pueblos', 'Propón cambios en pueblos y comunidades.', '#propuestas/pueblo', 'amarillo'],
            ['pin', 'Gestionar territorios', 'Propón cambios en departamentos y su relación cultural.', '#propuestas/territorio', 'arena'],
            ['documento', 'Borradores', 'Guarda avances de tus ediciones.', '#borradores', 'lila', resumen.misBorradores || ''],
            ['enviar', 'Enviar a revisión', 'Remite tus cambios para validación.', '#revision', 'azul']
          ], 'mosaico-cinco')}
        </section>
      </div>
      <aside class="columna-lateral">
        <section class="bloque">
          <h2 class="titulo-con-enlace">${icono('documento')}Mis borradores (${borradores.length})<a href="#borradores">Ver todos ${icono('chevron')}</a></h2>
          ${listaEditorial(borradores, 'No tienes borradores pendientes.', 'Modificado')}
        </section>
        <section class="bloque">
          <h2 class="titulo-con-enlace">${icono('enviar')}Enviados a revisión (${enRevision.length})<a href="#borradores/en_revision">Ver todos ${icono('chevron')}</a></h2>
          ${listaEditorial(enRevision, 'No tienes contenido en revisión.', 'Enviado')}
        </section>
        ${resumen.misPropuestasPendientes ? `<p class="nota">Tienes <strong>${h(resumen.misPropuestasPendientes)}</strong> propuestas territoriales pendientes de revisión.</p>` : ''}
      </aside>
    </div>`;
}

// ---------- Kevin (ADMINISTRADOR) ----------
async function inicioAdministrador(contenedor, resumen) {
  const [resumenAuditoria, ultimos] = await Promise.all([
    App.request('/api/admin/auditoria/resumen'),
    App.request('/api/admin/auditoria?tamano=5')
  ]);
  contenedor.innerHTML = heroe({texto: ROL_DESCRIPCION.ADMINISTRADOR, variante: 'heroe-kevin'}) +
    estadisticas(INDICADORES_GENERALES, resumen) + `
    <div class="rejilla-dos rejilla-kevin">
      <section class="bloque">
        <h2>${icono('capas')}Gestión de administración</h2>
        ${mosaico([
          ['personas', 'Gestionar usuarios', 'Activar, desactivar y asignar roles autorizados.', '#cuentas'],
          ['escudo', 'Roles y permisos', 'Consulta los permisos de cada rol.', '#permisos'],
          ['engranaje', 'Configuración', 'Parámetros operativos del sistema.', '#operativa'],
          ['capas', 'Catálogos territoriales', 'Administrar departamentos, pueblos y relaciones.', '#catalogos'],
          ['flujo', 'Solicitudes y flujo', 'Aprobar o rechazar contenido.', '#aprobaciones', 'verde', resumen.solicitudes || ''],
          ['candado', 'Seguridad', 'Monitorear accesos y políticas de seguridad.', '#seguridad']
        ], 'mosaico-lista')}
      </section>
      <section class="bloque">
        <h2>${icono('barras')}Actividad del sistema <small>(últimos 7 días)</small></h2>
        ${graficoActividad(resumenAuditoria.actividadUltimos7Dias || [])}
      </section>
    </div>
    <div class="rejilla-dos rejilla-ancha">
      <section class="bloque">
        <h2 class="titulo-con-enlace">${icono('documento')}Últimos registros de auditoría<a href="#auditoria">Ver todos ${icono('chevron')}</a></h2>
        ${tablaAuditoria(ultimos.registros)}
      </section>
      <section class="bloque">
        <h2>${icono('escudo')}Estado de seguridad</h2>
        ${estadoSeguridad(resumen)}
      </section>
    </div>`;
}

// conteos: [{fecha: 'AAAA-MM-DD', total}] calculados en el backend.
function graficoActividad(conteos) {
  const maximo = Math.max(0, ...conteos.map(c => c.total));
  if (!maximo) return vacio('Sin actividad registrada en los últimos 7 días.');
  const escala = Math.max(4, Math.ceil(maximo / 4) * 4);
  const nombres = ['Dom', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb'];
  const dia = texto => { const [a, m, d] = texto.split('-').map(Number); return new Date(a, m - 1, d); };
  return `<div class="grafico" role="img" aria-label="Acciones registradas automáticamente por día">
    <div class="grafico-eje">${[4, 3, 2, 1, 0].map(n => `<span>${escala * n / 4}</span>`).join('')}</div>
    <div class="grafico-barras">${conteos.map(c => `
      <div class="grafico-columna"><span class="grafico-barra ${c.total === maximo ? 'maxima' : ''}" style="height:${c.total / escala * 100}%" title="${h(c.total)} registros"></span>
      <small>${nombres[dia(c.fecha).getDay()]}</small></div>`).join('')}</div>
  </div><p class="nota-grafico">Acciones registradas automáticamente por el sistema, por día.</p>`;
}

function chipResultado(r) {
  if (r.origen === 'MANUAL') return `<span class="resultado resultado-manual">${icono('lapiz')}Registro manual</span>`;
  if (r.resultado === 'FALLIDO') return `<span class="resultado resultado-fallido">${icono('equis')}Fallido</span>`;
  return `<span class="resultado">${icono('exito')}Exitoso</span>`;
}

function tablaAuditoria(registros) {
  if (!registros.length) return vacio('Todavía no existen actividades registradas.');
  return `<div class="tabla-envoltura"><table class="tabla-auditoria">
    <thead><tr><th>Fecha y hora</th><th>Usuario</th><th>Acción</th><th>Módulo</th><th>Resultado</th></tr></thead>
    <tbody>${registros.map(r => `<tr>
      <td>${icono('reloj')}${fecha(r.fecha)}</td><td>${icono('perfil')}${h(r.usuarioNombre || r.usuarioCorreo || 'Sin sesión')}</td>
      <td>${h(r.tipoAccionEtiqueta)}</td><td>${h(r.moduloEtiqueta)}</td>
      <td>${chipResultado(r)}</td></tr>`).join('')}</tbody>
  </table></div>`;
}

function estadoSeguridad(resumen) {
  const filas = [
    ['Autenticación JWT', 'Activa', true],
    ['Control de roles y permisos', 'Activo', true],
    ['Registro de auditoría', 'Activo', true],
    ['Cuentas inactivas', String(resumen.cuentasInactivas ?? 0), !resumen.cuentasInactivas]
  ];
  return `<ul class="lista-seguridad">${filas.map(([t, v, ok]) => `
    <li>${icono('exito', ok ? 'ok' : 'aviso')}<span>${h(t)}</span><strong class="${ok ? 'ok' : 'aviso'}">${h(v)}</strong></li>`).join('')}</ul>
    <a class="boton boton-borde boton-peque" href="#seguridad">Ver controles de seguridad</a>`;
}

// ---------- Alexis (SUPER_USUARIO) ----------
async function inicioSuperUsuario(contenedor, resumen) {
  const [pendientes, propuestas, actividad] = await Promise.all([
    App.request('/api/editorial/palabras?estado=EN_REVISION'),
    App.request('/api/editorial/propuestas-territoriales'),
    App.request('/api/admin/actividad-reciente')
  ]);
  const solicitudes = [
    ...pendientes.map(p => ({tipo: 'Palabra', ico: 'lapiz', clase: 'amarillo', id: p.palabraId, titulo: `${p.espanol} (${p.lengua})`,
      autor: p.modificadoPor || p.creadoPor, fecha: p.fechaModificacion})),
    ...propuestas.filter(p => p.estado === 'PENDIENTE').map(p => ({tipo: 'Territorio', ico: 'pin', clase: 'lila', propuesta: p.id,
      titulo: p.descripcion, autor: p.propuestoPor, fecha: p.fechaPropuesta}))
  ];

  contenedor.innerHTML = heroe({texto: ROL_DESCRIPCION.SUPER_USUARIO, variante: 'heroe-alexis'}) +
    estadisticas(INDICADORES_GENERALES, resumen) + `
    <div class="rejilla-dos">
      <section class="bloque">
        <h2>${icono('personas')}Acceso rápido</h2>
        ${mosaico([
          ['libro', 'Palabras', '', '#palabras'],
          ['capas', 'Categorías', '', '#categorias'],
          ['globo', 'Lenguas', '', '#lenguas'],
          ['personas', 'Pueblos y territorios', '', '#pueblos'],
          ['usuarioClave', 'Usuarios y permisos', '', '#usuarios'],
          ['escudo', 'Aprobar cambios', '', '#aprobaciones', 'verde', resumen.solicitudes || ''],
          ['imagen', 'Imágenes', '', '#catalogos/imagenes'],
          ['barras', 'Reportes', '', '#reportes']
        ], 'mosaico-rapido')}
      </section>
      <section class="bloque">
        <h2 class="titulo-con-enlace">${icono('reloj')}Solicitudes pendientes <span class="contador-redondo ${solicitudes.length ? '' : 'hidden'}">${solicitudes.length}</span>
          <a href="#aprobaciones">Ver todas ${icono('chevron')}</a></h2>
        <div id="listaSolicitudes">${listaSolicitudes(solicitudes)}</div>
        ${resumen.sugerenciasPendientes ? `<p class="nota">Además hay <strong>${h(resumen.sugerenciasPendientes)}</strong> sugerencias por moderar en <a href="/admin.html#sugerencias">Administración</a>.</p>` : ''}
      </section>
    </div>
    <div class="rejilla-dos">
      <section class="bloque">
        <h2 class="titulo-con-enlace">${icono('reloj')}Actividad reciente<a href="#auditoria-sistema">Ver historial ${icono('chevron')}</a></h2>
        ${actividad.length ? `<ul class="lista-actividad">${actividad.slice(0, 5).map(a => `
          <li><span class="actividad-icono estado-${h(a.estadoNuevo || 'BORRADOR')}">${icono(a.estadoNuevo === 'PUBLICADA' ? 'exito' : 'lapiz')}</span>
            <span><strong>${h(String(a.accion).replaceAll('_', ' ').toLowerCase())}:</strong> ${h(a.palabraEspanol || 'Palabra #' + a.palabraId)} · ${h(a.usuarioCorreo)}</span>
            <small>${hace(a.fecha)}</small></li>`).join('')}</ul>`
          : vacio('Aún no hay actividad editorial registrada.')}
      </section>
      <section class="bloque bloque-auditoria">
        <h2>${icono('escudo')}Auditoría del sistema</h2>
        <p>Registra y consulta todas las acciones realizadas en el sistema (usuarios, contenido, aprobaciones y publicaciones).
          Hay <strong>${h(resumen.registrosAuditoria ?? 0)}</strong> registros.</p>
        <a class="boton boton-borde" href="#auditoria-sistema">${icono('documento')}Ver auditoría</a>
      </section>
    </div>`;

  document.getElementById('listaSolicitudes').addEventListener('click', async event => {
    const boton = event.target.closest('[data-decision]');
    if (!boton) return;
    const fila = boton.closest('[data-solicitud]');
    const decision = boton.dataset.decision;
    let observaciones = null;
    if (decision === 'RECHAZAR') {
      observaciones = await pedirObservaciones('Rechazar solicitud');
      if (!observaciones) return;
    }
    try {
      if (fila.dataset.palabra) {
        await App.request(`/api/editorial/palabras/${fila.dataset.palabra}/revision`, {
          method: 'POST', body: JSON.stringify({decision, observaciones})
        });
      } else {
        await App.request(`/api/editorial/propuestas-territoriales/${fila.dataset.propuesta}/revision`, {
          method: 'PATCH', body: JSON.stringify({decision, observaciones})
        });
      }
      App.toast(decision === 'APROBAR' ? 'Solicitud aprobada.' : 'Solicitud rechazada con observaciones.');
      resumenActual = null;
      await abrirSeccion();
      actualizarAvisos();
    } catch (error) {
      App.toast(error.message);
    }
  });
}

function listaSolicitudes(solicitudes) {
  if (!solicitudes.length) return vacio('No hay solicitudes pendientes.');
  return `<ul class="lista-solicitudes">${solicitudes.slice(0, 4).map(s => `
    <li data-solicitud ${s.id ? `data-palabra="${h(s.id)}"` : `data-propuesta="${h(s.propuesta)}"`}>
      <span class="solicitud-icono color-${s.clase}">${icono(s.ico)}</span>
      <div><strong>${h(s.titulo)}</strong><small>Por: ${h(s.autor || '—')} · ${hace(s.fecha)}</small></div>
      <span class="etiqueta-tipo color-${s.clase}">${h(s.tipo)}</span>
      <button class="boton boton-aprobar boton-peque" type="button" data-decision="APROBAR">${icono('exito')}Aprobar</button>
      <button class="boton boton-rechazar boton-peque" type="button" data-decision="RECHAZAR">${icono('equis')}Rechazar</button>
    </li>`).join('')}</ul>`;
}

// =====================================================================
// MODULOS DE CONSULTA COMUNES A LOS CUATRO ROLES
// Cada modulo tiene ruta, encabezado y datos propios dentro del panel.
// =====================================================================
const ROLES_EDITORIALES = ['EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO'];
const cacheConsultas = new Map();
function consultar(url) {
  if (!cacheConsultas.has(url)) {
    cacheConsultas.set(url, App.request(url).catch(error => { cacheConsultas.delete(url); throw error; }));
  }
  return cacheConsultas.get(url);
}
const normalizar = valor => String(valor || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
const unicos = valores => [...new Set(valores.filter(v => typeof v === 'string' && v.trim()))];
const fuenteEnlace = (nombre, url) => {
  if (!nombre && !url) return '<span class="apagado">Sin fuente registrada.</span>';
  return url && /^https?:\/\//i.test(url)
    ? `${nombre ? `${h(nombre)} · ` : ''}<a href="${h(url)}" target="_blank" rel="noopener noreferrer">Consultar fuente</a>`
    : h(nombre);
};
function tabla(cabeceras, filas, textoVacio) {
  return filas.length
    ? `<div class="tabla-envoltura"><table class="tabla-auditoria tabla-modulo"><thead><tr>${cabeceras.map(c => `<th>${h(c)}</th>`).join('')}</tr></thead><tbody>${filas.join('')}</tbody></table></div>`
    : vacio(textoVacio);
}

// Imagenes de pueblos y regiones: primero las cargadas en el catalogo (base de
// datos); si no hay, las del repositorio documentadas en img/catalogo/imagenes.json.
let imagenesCatalogoPromesa = null;
function imagenesCatalogo() {
  if (!imagenesCatalogoPromesa) {
    imagenesCatalogoPromesa = Promise.all([
      App.request('/api/diccionario/catalogo/imagenes/PUEBLO').catch(() => []),
      App.request('/api/diccionario/catalogo/imagenes/REGION').catch(() => []),
      fetch('/img/catalogo/imagenes.json').then(r => r.ok ? r.json() : {pueblos: {}, regiones: {}}).catch(() => ({pueblos: {}, regiones: {}}))
    ]).then(([pueblos, regiones, manifiesto]) => ({
      pueblo: nombre => {
        const db = pueblos.find(i => i.nombre === nombre);
        if (db) return {url: db.imagenUrl, credito: db.fuenteNombre, fuenteUrl: db.fuenteUrl};
        const m = manifiesto.pueblos?.[nombre];
        return m ? {url: `/img/catalogo/${m.archivo}`, credito: `${m.autor} · ${m.licencia}`, fuenteUrl: m.fuente, descripcion: m.descripcion} : null;
      },
      region: (id, nombre) => {
        const db = regiones.find(i => String(i.entidadId) === String(id));
        if (db) return {url: db.imagenUrl, credito: db.fuenteNombre, fuenteUrl: db.fuenteUrl};
        const m = manifiesto.regiones?.[nombre];
        return m ? {url: `/img/catalogo/${m.archivo}`, credito: `${m.autor} · ${m.licencia}`, fuenteUrl: m.fuente, descripcion: m.descripcion} : null;
      }
    }));
  }
  return imagenesCatalogoPromesa;
}
function figuraCatalogo(imagen, alt) {
  return imagen
    ? `<figure class="tarjeta-catalogo-imagen"><img src="${h(imagen.url)}" alt="${h(alt)}" loading="lazy" />
        <figcaption>${imagen.fuenteUrl ? `<a href="${h(imagen.fuenteUrl)}" target="_blank" rel="noopener noreferrer">${h(imagen.credito || 'Fuente')}</a>` : h(imagen.credito || '')}</figcaption></figure>`
    : `<figure class="tarjeta-catalogo-imagen provisional"><img src="/img/logo.svg" alt="" loading="lazy" /><figcaption>Imagen provisional: sin fotografía verificada</figcaption></figure>`;
}

// ---------- PALABRAS ----------
async function renderPalabras(contenedor, sub) {
  const editorial = ROLES_EDITORIALES.includes(usuario.rol);
  const busquedaInicial = sub && sub.startsWith('q=') ? decodeURIComponent(sub.slice(2)) : '';
  const [lenguas, categorias] = await Promise.all([consultar('/api/diccionario/lenguas'), consultar('/api/diccionario/categorias')]);
  contenedor.innerHTML = encabezado('Palabras',
      editorial ? 'Palabras del diccionario y su estado editorial. Solo las publicadas son visibles para los usuarios.'
        : 'Palabras publicadas con su traducción, lengua, categoría y significado.',
      editorial ? '<button class="boton boton-principal" type="button" id="nuevaPalabra">Nueva palabra</button>' : '') + `
    <form class="acciones filtros-modulo" id="filtroPalabras" role="search">
      <div class="campo campo-ancho"><label for="fpTexto">Buscar</label><input id="fpTexto" placeholder="Palabra, traducción o significado" value="${h(busquedaInicial)}"></div>
      <div class="campo"><label for="fpLengua">Lengua</label><select id="fpLengua"><option value="">Todas</option>${lenguas.map(l => `<option value="${h(l.id)}">${h(l.nombre)}</option>`).join('')}</select></div>
      <div class="campo"><label for="fpCategoria">Categoría</label><select id="fpCategoria"><option value="">Todas</option>${categorias.map(c => `<option>${h(c)}</option>`).join('')}</select></div>
    </form>
    <section class="bloque" id="listaPalabras">${vacio('Cargando…')}</section>`;

  let palabras;
  const estados = new Map();
  if (editorial) {
    const [todas, editoriales] = await Promise.all([App.request('/api/admin/palabras'), App.request('/api/editorial/palabras').catch(() => [])]);
    palabras = todas;
    editoriales.forEach(e => estados.set(e.palabraId, e.estado));
  } else {
    palabras = await App.request('/api/diccionario/palabras');
  }

  const pintar = () => {
    const q = normalizar(document.getElementById('fpTexto').value.trim());
    const lengua = document.getElementById('fpLengua').value;
    const categoria = document.getElementById('fpCategoria').value;
    const filtradas = palabras.filter(p => (!lengua || String(p.lengua?.id) === lengua)
      && (!categoria || p.categoria === categoria)
      && (!q || [p.espanol, App.firstTranslation(p), p.significado].some(v => normalizar(v).includes(q))));
    document.getElementById('listaPalabras').innerHTML = `<p class="nota">${filtradas.length} palabra(s).</p>` + tabla(
      ['Palabra', 'Traducción', 'Lengua', 'Categoría', 'Significado', ...(editorial ? ['Estado'] : []), 'Acciones'],
      filtradas.map(p => `<tr>
        <td><strong>${h(p.espanol)}</strong></td><td>${h(App.firstTranslation(p))}</td><td>${h(p.lengua?.nombre)}</td>
        <td>${h(p.categoria)}</td><td>${h(p.significado)}</td>
        ${editorial ? `<td>${estados.has(p.id) ? estadoChip(estados.get(p.id)) : '<span class="apagado">—</span>'}</td>` : ''}
        <td><div class="acciones-tabla">
          <button class="boton boton-borde boton-peque" type="button" data-ver="${h(p.id)}">Ver ficha</button>
          ${editorial ? `<button class="boton boton-amarillo boton-peque" type="button" data-editar="${h(p.id)}">Editar</button>` : ''}
          ${usuario.rol === 'USUARIO' ? `<button class="boton boton-borde boton-peque" type="button" data-favorito="${h(p.id)}" aria-pressed="${p.favorito ? 'true' : 'false'}">${p.favorito ? '♥ En favoritos' : '♡ Favorito'}</button>` : ''}
        </div></td></tr>`),
      'No hay palabras con esos filtros.');
  };
  document.getElementById('filtroPalabras').addEventListener('input', pintar);
  document.getElementById('filtroPalabras').addEventListener('submit', event => event.preventDefault());
  document.getElementById('listaPalabras').addEventListener('click', async event => {
    const ver = event.target.closest('[data-ver]');
    const editar = event.target.closest('[data-editar]');
    const favorito = event.target.closest('[data-favorito]');
    if (ver) return verFichaPalabra(palabras.find(p => String(p.id) === ver.dataset.ver));
    if (editar) return formularioPalabra(palabras.find(p => String(p.id) === editar.dataset.editar), lenguas, categorias, () => renderPalabras(contenedor));
    if (favorito) {
      const palabra = palabras.find(p => String(p.id) === favorito.dataset.favorito);
      try {
        await App.request(`/api/usuario/favoritos/${encodeURIComponent(palabra.id)}`, {method: palabra.favorito ? 'DELETE' : 'POST'});
        palabra.favorito = !palabra.favorito;
        App.toast(palabra.favorito ? 'Guardado en favoritos.' : 'Eliminado de favoritos.');
        pintar();
      } catch (error) {
        App.toast(error.message);
      }
    }
  });
  if (editorial) {
    document.getElementById('nuevaPalabra').addEventListener('click', () => formularioPalabra(null, lenguas, categorias, () => renderPalabras(contenedor)));
    if (sub === 'nueva') formularioPalabra(null, lenguas, categorias, () => renderPalabras(contenedor));
  }
  pintar();
}

async function verFichaPalabra(palabra) {
  if (!palabra) return;
  const ficha = await App.request(`/api/diccionario/palabras/${encodeURIComponent(palabra.id)}/ficha`).catch(() => null);
  const lista = valores => valores?.length ? valores.map(h).join(' · ') : '<span class="apagado">Sin registro.</span>';
  mostrarDialogo(palabra.espanol, `
    <dl class="clave-valor">
      <dt>Traducción</dt><dd>${(palabra.traducciones || []).map(t => `${h(t.traduccion)} <small>(${h(t.lengua)})</small>`).join('<br>') || '—'}</dd>
      <dt>Lengua</dt><dd>${h(palabra.lengua?.nombre)} · ${h(palabra.lengua?.familiaLinguistica || 'Familia no registrada')}</dd>
      <dt>Categoría</dt><dd>${h(palabra.categoria)}</dd>
      <dt>Significado</dt><dd>${h(palabra.significado)}</dd>
      <dt>Ejemplos</dt><dd>${(palabra.ejemplos || []).map(h).join('<br>') || '<span class="apagado">Sin ejemplos.</span>'}</dd>
      <dt>Pueblo o comunidad</dt><dd>${h(ficha?.pueblo?.nombre || palabra.puebloComunidad || '—')}</dd>
      <dt>Departamento(s)</dt><dd>${lista(ficha?.departamentos)}</dd>
      <dt>Región(es)</dt><dd>${lista(ficha?.regiones)}</dd>
      <dt>Información cultural</dt><dd>${h(ficha?.informacionCultural || 'No documentada.')}</dd>
      <dt>Fuente</dt><dd>${fuenteEnlace(ficha?.fuenteNombre, ficha?.fuenteUrl)}</dd>
    </dl>`);
}

function formularioPalabra(palabra, lenguas, categorias, alGuardar) {
  const traduccion = palabra?.traducciones?.[0];
  mostrarDialogo(palabra ? `Editar «${palabra.espanol}»` : 'Nueva palabra', `
    <form class="formulario" id="formPalabra">
      <div class="fila">
        <div class="campo"><label for="wEspanol">Palabra en español</label><input id="wEspanol" required maxlength="120" value="${h(palabra?.espanol)}"></div>
        <div class="campo"><label for="wCategoria">Categoría</label><input id="wCategoria" required maxlength="80" list="wCategorias" value="${h(palabra?.categoria)}">
          <datalist id="wCategorias">${categorias.map(c => `<option value="${h(c)}"></option>`).join('')}</datalist></div>
      </div>
      <div class="campo"><label for="wSignificado">Significado</label><textarea id="wSignificado" required maxlength="500">${h(palabra?.significado)}</textarea></div>
      <div class="fila">
        <div class="campo"><label for="wLengua">Lengua</label><select id="wLengua" required>${lenguas.map(l => `<option value="${h(l.id)}" ${String(l.id) === String(palabra?.lengua?.id) ? 'selected' : ''}>${h(l.nombre)}</option>`).join('')}</select></div>
        <div class="campo"><label for="wTraduccion">Traducción</label><input id="wTraduccion" maxlength="150" value="${h(traduccion?.traduccion)}"></div>
      </div>
      <div class="fila">
        <div class="campo"><label for="wEjemplo">Ejemplo de uso</label><input id="wEjemplo" maxlength="255" value="${h(palabra?.ejemplos?.[0])}"></div>
        <div class="campo"><label for="wPueblo">Pueblo o comunidad</label><input id="wPueblo" maxlength="100" value="${h(palabra?.puebloComunidad)}"></div>
      </div>
      ${usuario.rol === 'EDITOR' ? '<p class="nota">Al guardar, la palabra queda en <strong>borrador</strong>. Envíala a revisión desde «Enviar a revisión».</p>' : ''}
      <div class="acciones"><button class="boton boton-principal" type="submit">Guardar</button></div>
    </form>`);
  document.getElementById('formPalabra').addEventListener('submit', async event => {
    event.preventDefault();
    const valor = id => document.getElementById(id).value.trim();
    const lenguaId = Number(valor('wLengua'));
    const otrasTraducciones = (palabra?.traducciones || []).slice(1).map(t => ({traduccion: t.traduccion, lenguaId: t.lenguaId}));
    const cuerpo = {
      espanol: valor('wEspanol'), categoria: valor('wCategoria'), significado: valor('wSignificado'), lenguaId,
      puebloComunidad: valor('wPueblo') || null, regionId: palabra?.regionId || null,
      traducciones: [...(valor('wTraduccion') ? [{traduccion: valor('wTraduccion'), lenguaId}] : []), ...otrasTraducciones],
      ejemplos: [...(valor('wEjemplo') ? [valor('wEjemplo')] : []), ...(palabra?.ejemplos || []).slice(1)],
      audios: (palabra?.audios || []).map(a => ({urlAudio: a.urlAudio, tipo: a.tipo}))
    };
    try {
      await App.request(palabra ? `/api/admin/palabras/${encodeURIComponent(palabra.id)}` : '/api/admin/palabras',
        {method: palabra ? 'PUT' : 'POST', body: JSON.stringify(cuerpo)});
      document.getElementById('dialogo').close();
      App.toast(palabra ? 'Palabra actualizada.' : 'Palabra creada.');
      cacheConsultas.clear();
      alGuardar();
    } catch (error) {
      App.toast(error.message);
    }
  });
}

// ---------- LENGUAS ----------
async function renderLenguas(contenedor) {
  const administra = esAdministrativo();
  const [lenguas, palabras] = await Promise.all([App.request('/api/diccionario/lenguas'), consultar('/api/diccionario/palabras')]);
  contenedor.innerHTML = encabezado('Lenguas', 'Lenguas registradas en el diccionario con su familia lingüística y región.',
      administra ? '<button class="boton boton-principal" type="button" id="nuevaLengua">Nueva lengua</button>'
        : usuario.rol === 'EDITOR' ? '<a class="boton boton-amarillo" href="#propuestas/lengua">Proponer modificación</a>' : '') + `
    <section class="bloque">${tabla(['Lengua', 'Familia lingüística', 'Región', 'Palabras publicadas', ...(administra ? ['Acciones'] : [])],
      lenguas.map(l => `<tr><td><strong>${h(l.nombre)}</strong></td><td>${h(l.familiaLinguistica || '—')}</td><td>${h(l.region || '—')}</td>
        <td>${palabras.filter(p => p.lengua?.id === l.id).length}</td>
        ${administra ? `<td><button class="boton boton-borde boton-peque" type="button" data-editar-lengua="${h(l.id)}">Editar</button></td>` : ''}</tr>`),
      'Aún no hay lenguas registradas.')}
      <p class="nota">${lenguas.length} lengua(s) registradas.</p></section>`;
  if (!administra) return;
  const regiones = await consultar('/api/diccionario/regiones');
  const formulario = lengua => {
    mostrarDialogo(lengua ? `Editar ${lengua.nombre}` : 'Nueva lengua', `
      <form class="formulario" id="formLengua">
        <div class="campo"><label for="lNombre">Nombre</label><input id="lNombre" required maxlength="100" value="${h(lengua?.nombre)}"></div>
        <div class="campo"><label for="lRegion">Región</label><select id="lRegion" required>${regiones.map(r => `<option value="${h(r.id)}" ${String(r.id) === String(lengua?.regionId) ? 'selected' : ''}>${h(r.nombre)}</option>`).join('')}</select></div>
        <div class="campo"><label for="lFamilia">Familia lingüística</label><input id="lFamilia" maxlength="100" value="${h(lengua?.familiaLinguistica)}"></div>
        <div class="acciones"><button class="boton boton-principal" type="submit">Guardar</button></div>
      </form>`);
    document.getElementById('formLengua').addEventListener('submit', async event => {
      event.preventDefault();
      const cuerpo = {nombre: lNombre.value.trim(), regionId: Number(lRegion.value), familiaLinguistica: lFamilia.value.trim() || null};
      try {
        await App.request(lengua ? `/api/admin/lenguas/${encodeURIComponent(lengua.id)}` : '/api/admin/lenguas', {method: lengua ? 'PUT' : 'POST', body: JSON.stringify(cuerpo)});
        document.getElementById('dialogo').close();
        App.toast('Lengua guardada.');
        cacheConsultas.clear();
        renderLenguas(contenedor);
      } catch (error) {
        App.toast(error.message);
      }
    });
  };
  document.getElementById('nuevaLengua').addEventListener('click', () => formulario(null));
  contenedor.querySelectorAll('[data-editar-lengua]').forEach(b => b.addEventListener('click', () => formulario(lenguas.find(l => String(l.id) === b.dataset.editarLengua))));
}

// ---------- CATEGORIAS ----------
async function renderCategorias(contenedor) {
  const [categorias, palabras] = await Promise.all([App.request('/api/diccionario/categorias'), consultar('/api/diccionario/palabras')]);
  contenedor.innerHTML = encabezado('Categorías', 'Categorías temáticas del diccionario y las palabras publicadas en cada una.') + (categorias.length
    ? `<div class="rejilla-catalogo">${categorias.map(c => {
        const deCategoria = palabras.filter(p => p.categoria === c);
        return `<article class="tarjeta-catalogo"><div class="tarjeta-catalogo-texto">
          <span class="etiqueta-tipo">Categoría</span><h2>${h(c)}</h2>
          <p>${deCategoria.length} palabra(s) publicada(s)</p>
          <p class="apagado">${deCategoria.map(p => h(p.espanol)).join(' · ') || 'Sin palabras publicadas.'}</p>
          <a class="boton boton-borde boton-peque" href="#palabras">Ver palabras</a></div></article>`;
      }).join('')}</div>`
    : vacio('Aún no hay categorías registradas.'));
}

// ---------- TRADUCCIONES ----------
async function renderTraducciones(contenedor) {
  const palabras = await consultar('/api/diccionario/palabras');
  const filas = palabras.flatMap(p => (p.traducciones || []).map(t => ({p, t})));
  contenedor.innerHTML = encabezado('Traducciones', 'Traducciones publicadas: palabra en español (origen) y su equivalente en la lengua materna (destino).') + `
    <section class="bloque">${tabla(['Español (origen)', 'Traducción (destino)', 'Lengua de destino', 'Categoría'],
      filas.map(({p, t}) => `<tr><td><strong>${h(p.espanol)}</strong></td><td>${h(t.traduccion)}</td><td>${h(t.lengua || p.lengua?.nombre)}</td><td>${h(p.categoria)}</td></tr>`),
      'Aún no hay traducciones publicadas.')}
      <p class="nota">${filas.length} traducción(es) publicada(s).</p></section>`;
}

// ---------- PUEBLOS Y TERRITORIOS (modulo unificado) ----------
async function datosTerritoriales() {
  const [pueblos, relaciones, departamentos, regiones] = await Promise.all([
    consultar('/api/diccionario/pueblos-comunidades/catalogo'),
    consultar('/api/diccionario/relaciones-territoriales'),
    consultar('/api/diccionario/departamentos/catalogo'),
    consultar('/api/diccionario/regiones-naturales')
  ]);
  const departamentoPorId = new Map(departamentos.map(d => [d.id, d]));
  const fichas = pueblos.map(p => {
    const propias = relaciones.filter(r => r.puebloComunidadId === p.id);
    return {
      ...p, relaciones: propias,
      departamentos: unicos(propias.map(r => r.departamento)),
      regiones: unicos(propias.flatMap(r => departamentoPorId.get(r.departamentoId)?.regiones || [])),
      lenguas: unicos(propias.map(r => r.lengua))
    };
  }).sort((a, b) => (b.relaciones.length > 0) - (a.relaciones.length > 0) || a.nombre.localeCompare(b.nombre, 'es'));
  return {pueblos: fichas, relaciones, departamentos, regiones, departamentoPorId};
}

async function renderPueblos(contenedor) {
  const [{pueblos, regiones, departamentoPorId}, imagenes] = await Promise.all([datosTerritoriales(), imagenesCatalogo()]);
  const accion = {
    EDITOR: '<a class="boton boton-amarillo" href="#propuestas/pueblo">Proponer un cambio</a>',
    ADMINISTRADOR: '<a class="boton boton-amarillo" href="#catalogos/pueblos">Administrar catálogo</a>',
    SUPER_USUARIO: '<a class="boton boton-amarillo" href="#catalogos/pueblos">Administrar catálogo</a>'
  }[usuario.rol] || '';
  contenedor.innerHTML = encabezado('Pueblos y territorios',
      'Pueblos y comunidades con su lengua, departamento, región natural, descripción cultural e imagen cuando existen datos verificados.', accion) + `
    <form class="acciones filtros-modulo" id="filtroPueblos" role="search">
      <div class="campo campo-ancho"><label for="ptTexto">Buscar</label><input id="ptTexto" placeholder="Pueblo, departamento o lengua"></div>
      <div class="campo"><label for="ptRegion">Región</label><select id="ptRegion"><option value="">Todas</option>${regiones.map(r => `<option>${h(r.nombre)}</option>`).join('')}</select></div>
      <div class="campo"><label for="ptTipo">Tipo</label><select id="ptTipo"><option value="">Todos</option>${unicos(pueblos.map(p => p.tipoDescripcion)).map(t => `<option>${h(t)}</option>`).join('')}</select></div>
    </form>
    <p class="nota" id="ptConteo"></p>
    <div class="rejilla-catalogo" id="ptLista"></div>`;
  const pintar = () => {
    const q = normalizar(ptTexto.value.trim());
    const filtrados = pueblos.filter(p => (!ptRegion.value || p.regiones.includes(ptRegion.value))
      && (!ptTipo.value || p.tipoDescripcion === ptTipo.value)
      && (!q || [p.nombre, ...p.departamentos, ...p.lenguas].some(v => normalizar(v).includes(q))));
    ptConteo.textContent = `${filtrados.length} pueblo(s) o comunidad(es) · ${filtrados.filter(p => p.relaciones.length).length} con relación territorial documentada.`;
    ptLista.innerHTML = filtrados.length ? filtrados.map(p => `
      <article class="tarjeta-catalogo">
        ${figuraCatalogo(imagenes.pueblo(p.nombre), `Fotografía relacionada con ${p.nombre}`)}
        <div class="tarjeta-catalogo-texto">
          <span class="etiqueta-tipo">${h(p.tipoDescripcion || 'Sin clasificar')}</span><h2>${h(p.nombre)}</h2>
          ${p.relaciones.length ? `<p><strong>Lengua:</strong> ${p.lenguas.map(h).join(' · ')}</p>
            <p><strong>Departamento:</strong> ${p.departamentos.map(h).join(' · ')}</p>
            <p><strong>Región:</strong> ${p.regiones.map(h).join(' · ') || '—'}</p>` : '<p class="apagado">Sin relación territorial documentada todavía.</p>'}
          <button class="boton boton-borde boton-peque" type="button" data-pueblo="${h(p.id)}">Ver información</button>
        </div>
      </article>`).join('') : vacio('No hay pueblos o comunidades con esos filtros.');
  };
  document.getElementById('filtroPueblos').addEventListener('input', pintar);
  document.getElementById('filtroPueblos').addEventListener('submit', event => event.preventDefault());
  ptLista.addEventListener('click', event => {
    const boton = event.target.closest('[data-pueblo]');
    if (!boton) return;
    const p = pueblos.find(x => String(x.id) === boton.dataset.pueblo);
    const imagen = imagenes.pueblo(p.nombre);
    mostrarDialogo(p.nombre, `
      ${imagen ? figuraCatalogo(imagen, `Fotografía relacionada con ${p.nombre}`) : ''}
      <dl class="clave-valor">
        <dt>Tipo</dt><dd>${h(p.tipoDescripcion || 'Sin clasificar')}</dd>
        <dt>Descripción cultural</dt><dd>${h(p.descripcionCultural || 'No hay una descripción cultural documentada.')}</dd>
        <dt>Fuente del registro</dt><dd>${fuenteEnlace(p.fuenteNombre, p.fuenteUrl)}</dd>
        ${p.observaciones ? `<dt>Observaciones</dt><dd>${h(p.observaciones)}</dd>` : ''}
      </dl>
      <h3>Relación territorial</h3>
      ${p.relaciones.length ? `<ul class="lista">${p.relaciones.map(r => `<li><div class="lista-texto">
        <strong>${h(r.departamento)} <small>(${(departamentoPorId.get(r.departamentoId)?.regiones || []).map(h).join(' · ')})</small></strong>
        <small>Lengua: ${h(r.lengua)}</small><small>Fuente: ${fuenteEnlace(r.fuenteNombre, r.fuenteUrl)}</small>
        ${r.observaciones ? `<small>${h(r.observaciones)}</small>` : ''}</div></li>`).join('')}</ul>`
        : vacio('Sin relación territorial documentada.')}`);
  });
  pintar();
}

// ---------- REGIONES ----------
async function renderRegiones(contenedor) {
  const [{pueblos, departamentos, regiones}, imagenes, lenguas] = await Promise.all([datosTerritoriales(), imagenesCatalogo(), consultar('/api/diccionario/lenguas')]);
  contenedor.innerHTML = encabezado('Regiones', 'Regiones naturales de Colombia registradas en el catálogo, con sus departamentos, pueblos y lenguas.') + `
    <div class="rejilla-catalogo">${regiones.map(r => {
      const deptos = departamentos.filter(d => (d.regionIds || []).includes(r.id));
      const pueblosRegion = pueblos.filter(p => p.regiones.includes(r.nombre));
      const lenguasRegion = unicos([...lenguas.filter(l => l.region === r.nombre).map(l => l.nombre), ...pueblosRegion.flatMap(p => p.lenguas)]);
      return `<article class="tarjeta-catalogo">
        ${figuraCatalogo(imagenes.region(r.id, r.nombre), `Paisaje de ${r.nombre}`)}
        <div class="tarjeta-catalogo-texto"><span class="etiqueta-tipo">Región natural</span><h2>${h(r.nombre)}</h2>
          <p><strong>${deptos.length}</strong> departamento(s): ${deptos.map(d => h(d.nombre)).join(', ') || '—'}</p>
          <p><strong>Pueblos documentados:</strong> ${pueblosRegion.map(p => h(p.nombre)).join(', ') || '<span class="apagado">Sin relaciones documentadas.</span>'}</p>
          <p><strong>Lenguas:</strong> ${lenguasRegion.map(h).join(', ') || '<span class="apagado">Sin lenguas asociadas.</span>'}</p>
        </div></article>`;
    }).join('')}</div>`;
}

// ---------- TERRITORIO ----------
async function renderTerritorio(contenedor) {
  const {relaciones, departamentos} = await datosTerritoriales();
  contenedor.innerHTML = encabezado('Territorio', 'Departamentos de Colombia en el catálogo, con su región natural y los pueblos y lenguas documentados en cada uno.') + `
    <form class="acciones filtros-modulo" id="filtroTerritorio" role="search">
      <div class="campo campo-ancho"><label for="tTexto">Buscar departamento</label><input id="tTexto" placeholder="Nombre del departamento"></div>
      <label class="casilla"><input type="checkbox" id="tSoloDocumentados"> Solo con relaciones documentadas</label>
    </form>
    <section class="bloque" id="tLista"></section>`;
  const pintar = () => {
    const q = normalizar(tTexto.value.trim());
    const filas = departamentos.filter(d => (!q || normalizar(d.nombre).includes(q))
      && (!tSoloDocumentados.checked || relaciones.some(r => r.departamentoId === d.id)))
      .map(d => {
        const rel = relaciones.filter(r => r.departamentoId === d.id);
        return `<tr><td><strong>${h(d.nombre)}</strong></td><td>${h(d.codigoDane || '—')}</td><td>${h((d.regiones || []).join(' · ') || '—')}</td>
          <td>${unicos(rel.map(r => r.puebloComunidad)).map(h).join(', ') || '<span class="apagado">—</span>'}</td>
          <td>${unicos(rel.map(r => r.lengua)).map(h).join(', ') || '<span class="apagado">—</span>'}</td></tr>`;
      });
    tLista.innerHTML = `<p class="nota">${filas.length} departamento(s).</p>` + tabla(['Departamento', 'Código DANE', 'Región natural', 'Pueblos documentados', 'Lenguas'], filas, 'No hay departamentos con esos filtros.');
  };
  document.getElementById('filtroTerritorio').addEventListener('input', pintar);
  document.getElementById('filtroTerritorio').addEventListener('submit', event => event.preventDefault());
  pintar();
}

// ---------- FICHAS CULTURALES ----------
async function renderFichas(contenedor) {
  const editorial = ['EDITOR', 'SUPER_USUARIO'].includes(usuario.rol);
  const palabras = await consultar('/api/diccionario/palabras');
  const fichas = await Promise.all(palabras.map(p => App.request(`/api/diccionario/palabras/${encodeURIComponent(p.id)}/ficha`).then(f => ({p, f})).catch(() => ({p, f: null}))));
  const documentadas = fichas.filter(({f}) => f?.informacionCultural);
  contenedor.innerHTML = encabezado('Fichas culturales',
      'Ficha de cada palabra publicada: contexto cultural, territorio y fuente. La información cultural solo se muestra cuando está documentada.') + `
    <p class="nota">${documentadas.length} de ${fichas.length} ficha(s) con información cultural documentada.</p>
    <div class="rejilla-catalogo" id="rejillaFichas">${fichas.map(({p, f}) => `
      <article class="tarjeta-catalogo"><div class="tarjeta-catalogo-texto">
        <span class="etiqueta-tipo">${h(p.lengua?.nombre)} · ${h(p.categoria)}</span>
        <h2>${h(p.espanol)} <small>${h(App.firstTranslation(p))}</small></h2>
        <p>${f?.informacionCultural ? h(f.informacionCultural) : '<span class="apagado">Información cultural aún no documentada.</span>'}</p>
        <p><strong>Territorio:</strong> ${f?.departamentos?.length ? f.departamentos.map(h).join(' · ') : '<span class="apagado">Sin relación documentada.</span>'}</p>
        <p><strong>Fuente:</strong> ${fuenteEnlace(f?.fuenteNombre, f?.fuenteUrl)}</p>
        ${editorial ? `<button class="boton boton-amarillo boton-peque" type="button" data-ficha="${h(p.id)}">Documentar ficha</button>` : ''}
      </div></article>`).join('')}</div>
    ${editorial ? `<section class="bloque" id="fichaEditor">${vacio('Elige «Documentar ficha» en una palabra para editar su información cultural.')}</section>` : ''}`;
  if (editorial) {
    document.getElementById('rejillaFichas').addEventListener('click', event => {
      const boton = event.target.closest('[data-ficha]');
      if (!boton) return;
      editarFicha(boton.dataset.ficha).then(() => document.getElementById('fichaEditor').scrollIntoView({behavior: 'smooth'}));
    });
  }
}

// ---------- DESCARGAR FICHAS PDF (USUARIO) ----------
async function renderPdf(contenedor) {
  const palabras = await consultar('/api/diccionario/palabras');
  contenedor.innerHTML = encabezado('Descargar fichas PDF', 'Genera la ficha en PDF de cualquier palabra publicada.') + `
    <section class="bloque" id="listaPdf">${tabla(['Palabra', 'Traducción', 'Lengua', 'Categoría', 'Ficha'],
      palabras.map(p => `<tr><td><strong>${h(p.espanol)}</strong></td><td>${h(App.firstTranslation(p))}</td><td>${h(p.lengua?.nombre)}</td><td>${h(p.categoria)}</td>
        <td><button class="boton boton-principal boton-peque" type="button" data-pdf="${h(p.id)}">Descargar PDF</button></td></tr>`),
      'Aún no hay palabras publicadas.')}</section>`;
  document.getElementById('listaPdf').addEventListener('click', async event => {
    const boton = event.target.closest('[data-pdf]');
    if (!boton) return;
    const palabra = palabras.find(p => String(p.id) === boton.dataset.pdf);
    boton.disabled = true;
    const texto = boton.textContent;
    boton.textContent = 'Generando…';
    try {
      const pdf = await App.requestPdf(`/api/usuario/palabras/${encodeURIComponent(palabra.id)}/pdf`);
      const enlace = document.createElement('a');
      const url = URL.createObjectURL(pdf);
      enlace.href = url;
      enlace.download = `ficha-${normalizar(palabra.espanol).replace(/[^a-z0-9]+/g, '-') || palabra.id}.pdf`;
      document.body.appendChild(enlace);
      enlace.click();
      enlace.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (error) {
      App.toast(`No se pudo descargar la ficha: ${error.message}`);
    } finally {
      boton.disabled = false;
      boton.textContent = texto;
    }
  });
}

// ---------- FAVORITOS E HISTORIAL (USUARIO) ----------
async function renderFavoritos(contenedor) {
  const favoritos = await App.request('/api/usuario/favoritos');
  contenedor.innerHTML = encabezado('Favoritos', 'Palabras que guardaste para consultarlas después.') + `
    <section class="bloque" id="listaFavoritos">${tabla(['Palabra', 'Traducción', 'Lengua', 'Categoría', ''],
      favoritos.map(({palabra: p}) => `<tr><td><strong>${h(p.espanol)}</strong></td><td>${h(App.firstTranslation(p))}</td><td>${h(p.lengua?.nombre)}</td><td>${h(p.categoria)}</td>
        <td><button class="boton boton-borde boton-peque" type="button" data-quitar="${h(p.id)}">Quitar</button></td></tr>`),
      'Aún no tienes favoritos. Agrégalos desde «Palabras».')}</section>`;
  document.getElementById('listaFavoritos').addEventListener('click', async event => {
    const boton = event.target.closest('[data-quitar]');
    if (!boton) return;
    try {
      await App.request(`/api/usuario/favoritos/${encodeURIComponent(boton.dataset.quitar)}`, {method: 'DELETE'});
      App.toast('Eliminado de favoritos.');
      renderFavoritos(contenedor);
    } catch (error) {
      App.toast(error.message);
    }
  });
}

async function renderHistorial(contenedor) {
  const historial = await App.request('/api/usuario/historial');
  contenedor.innerHTML = encabezado('Historial', 'Tus consultas recientes en el diccionario.',
      historial.length ? '<button class="boton boton-borde" type="button" id="limpiarHistorial">Limpiar historial</button>' : '') + `
    <section class="bloque">${tabla(['Palabra', 'Traducción', 'Fecha'],
      historial.map(r => `<tr><td><strong>${h(r.palabra)}</strong></td><td>${h(r.traduccion)}</td><td>${fecha(r.fecha)}</td></tr>`),
      'Aún no tienes consultas registradas.')}</section>`;
  document.getElementById('limpiarHistorial')?.addEventListener('click', async () => {
    const ok = await confirmar({titulo: 'Limpiar historial', texto: 'Se borrarán todas tus consultas registradas.', boton: 'Limpiar'});
    if (!ok) return;
    await App.request('/api/usuario/historial', {method: 'DELETE'});
    App.toast('Historial eliminado.');
    renderHistorial(contenedor);
  });
}

// ---------- MI PERFIL (los cuatro roles) ----------
async function renderPerfil(contenedor) {
  const perfil = await App.request('/api/usuario/perfil');
  contenedor.innerHTML = encabezado('Mi perfil', 'Datos de tu cuenta y cambio de contraseña.') + `
    <div class="rejilla-dos">
      <section class="bloque"><h2>Datos de la cuenta</h2>
        <form class="formulario" id="formPerfil">
          <div class="campo"><label for="pfNombre">Nombre</label><input id="pfNombre" required maxlength="100" value="${h(perfil.nombre)}"></div>
          <div class="campo"><label for="pfCorreo">Correo</label><input id="pfCorreo" type="email" readonly value="${h(perfil.correo)}"></div>
          <p class="nota">Rol: <strong>${h(ROL_NOMBRE[usuario.rol])}</strong>. El correo identifica tu sesión y no se modifica desde aquí.</p>
          <div class="acciones"><button class="boton boton-principal" type="submit">Guardar cambios</button></div>
        </form></section>
      <section class="bloque"><h2>Cambiar contraseña</h2>
        <form class="formulario" id="formClave">
          <div class="campo"><label for="pfActual">Contraseña actual</label><input id="pfActual" type="password" required autocomplete="current-password"></div>
          <div class="campo"><label for="pfNueva">Nueva contraseña</label><input id="pfNueva" type="password" required minlength="6" autocomplete="new-password"></div>
          <div class="acciones"><button class="boton boton-principal" type="submit">Cambiar contraseña</button></div>
        </form></section>
    </div>`;
  document.getElementById('formPerfil').addEventListener('submit', async event => {
    event.preventDefault();
    try {
      await App.request('/api/usuario/perfil', {method: 'PUT', body: JSON.stringify({nombre: pfNombre.value.trim(), correo: perfil.correo})});
      document.getElementById('nombreUsuario').textContent = pfNombre.value.trim();
      App.toast('Perfil actualizado.');
    } catch (error) {
      App.toast(error.message);
    }
  });
  document.getElementById('formClave').addEventListener('submit', async event => {
    event.preventDefault();
    try {
      await App.request('/api/usuario/password', {method: 'PUT', body: JSON.stringify({actual: pfActual.value, nueva: pfNueva.value})});
      event.target.reset();
      App.toast('Contraseña actualizada.');
    } catch (error) {
      App.toast(error.message);
    }
  });
}

async function editarFicha(id) {
  const editor = document.getElementById('fichaEditor');
  editor.innerHTML = vacio('Cargando ficha…');
  const ficha = await App.request(`/api/diccionario/palabras/${encodeURIComponent(id)}/ficha`);
  editor.innerHTML = `
    <h2>2. Ficha de «${h(ficha.palabra.espanol)}»</h2>
    <p class="nota">Lengua: <strong>${h(ficha.palabra.lengua?.nombre)}</strong>${ficha.departamentos?.length ? ` · Territorio: <strong>${h(ficha.departamentos.join(', '))}</strong>` : ''}</p>
    <form class="formulario" id="fichaFormulario">
      <div class="campo"><label for="fInfo">Información cultural</label>
        <textarea id="fInfo" name="informacionCultural" maxlength="5000">${h(ficha.informacionCultural)}</textarea></div>
      <div class="fila">
        <div class="campo"><label for="fFuente">Nombre de la fuente</label><input id="fFuente" name="fuenteNombre" maxlength="300" value="${h(ficha.fuenteNombre)}"></div>
        <div class="campo"><label for="fUrl">URL de la fuente</label><input id="fUrl" name="fuenteUrl" type="url" maxlength="1000" value="${h(ficha.fuenteUrl)}"></div>
      </div>
      ${usuario.rol === 'EDITOR' ? '<p class="nota">Al guardar, la palabra vuelve a <strong>borrador</strong> y debe enviarse a revisión antes de publicarse.</p>' : ''}
      <div class="acciones"><button class="boton boton-principal" type="submit">Guardar ficha</button></div>
    </form>`;
  document.getElementById('fichaFormulario').addEventListener('submit', async event => {
    event.preventDefault();
    try {
      await App.request(`/api/admin/palabras/${encodeURIComponent(id)}/documentacion`, {
        method: 'PATCH', body: JSON.stringify(datosFormulario(event.target))
      });
      App.toast('Ficha cultural guardada.');
    } catch (error) {
      App.toast(error.message);
    }
  });
}

// =====================================================================
// FLUJO EDITORIAL: BORRADORES Y ENVIO A REVISION
// =====================================================================

async function renderBorradores(contenedor, filtroInicial) {
  const enviar = filtroInicial === 'ENVIABLES';
  contenedor.innerHTML = encabezado(
    enviar ? 'Enviar a revisión' : 'Borradores',
    enviar
      ? 'Borradores y contenido devuelto que puedes enviar a revisión. Otra persona con rol de aprobación lo revisará.'
      : (usuario.rol === 'EDITOR' ? 'Contenido que creaste o modificaste y su estado editorial.' : 'Estado editorial de todo el contenido.'),
    '<a class="boton boton-principal" href="#palabras/nueva">Nueva palabra</a>') + `
    <div class="pestanas" id="filtrosEstado">
      ${(enviar ? [['ENVIABLES', 'Pendientes de enviar']] : [['', 'Todos'], ['BORRADOR', 'Borradores'], ['EN_REVISION', 'En revisión'], ['RECHAZADA', 'Devueltos'], ['PUBLICADA', 'Publicados']])
        .map(([valor, texto]) => `<button class="pestana" type="button" data-estado="${valor}">${texto}</button>`).join('')}
    </div>
    <section class="bloque" id="listaEditorial"></section>`;

  const cargar = async estado => {
    document.querySelectorAll('#filtrosEstado .pestana').forEach(b => b.classList.toggle('activa', b.dataset.estado === estado));
    const lista = document.getElementById('listaEditorial');
    lista.innerHTML = vacio('Cargando…');
    let palabras = await App.request(`/api/editorial/palabras${estado && estado !== 'ENVIABLES' ? `?estado=${estado}` : ''}`);
    if (estado === 'ENVIABLES') palabras = palabras.filter(p => p.estado === 'BORRADOR' || p.estado === 'RECHAZADA');
    lista.innerHTML = palabras.length ? palabras.map(tarjetaEditorial).join('') : vacio('No hay contenido en este estado.');
  };

  document.getElementById('filtrosEstado').addEventListener('click', event => {
    const boton = event.target.closest('[data-estado]');
    if (boton) cargar(boton.dataset.estado);
  });
  document.getElementById('listaEditorial').addEventListener('click', async event => {
    const enviarBoton = event.target.closest('[data-enviar]');
    const historialBoton = event.target.closest('[data-historial]');
    if (historialBoton) return verHistorial(historialBoton.dataset.historial);
    if (!enviarBoton) return;
    enviarBoton.disabled = true;
    try {
      await App.request(`/api/editorial/palabras/${enviarBoton.dataset.enviar}/enviar-revision`, {method: 'POST'});
      App.toast('Contenido enviado a revisión.');
      await cargar(document.querySelector('#filtrosEstado .pestana.activa')?.dataset.estado || '');
    } catch (error) {
      App.toast(error.message);
      enviarBoton.disabled = false;
    }
  });
  await cargar(enviar ? 'ENVIABLES' : filtroInicial);
}

function tarjetaEditorial(p) {
  const enviable = p.estado === 'BORRADOR' || p.estado === 'RECHAZADA';
  return `
    <article class="tarjeta-revision">
      <header><h3>${h(p.espanol)}</h3>${estadoChip(p.estado)}</header>
      <div class="meta">
        <span>Lengua: ${h(p.lengua)}</span><span>Categoría: ${h(p.categoria)}</span>
        <span>Creado por: ${h(p.creadoPor || 'registro anterior')}</span>
        <span>Última modificación: ${h(p.modificadoPor || '—')} · ${fecha(p.fechaModificacion)}</span>
        ${p.revisadoPor ? `<span>Revisado por: ${h(p.revisadoPor)} · ${fecha(p.fechaRevision)}</span>` : ''}
      </div>
      ${p.estado === 'RECHAZADA' && p.observacionesRevision ? `<div class="observacion"><strong>Observaciones de revisión:</strong> ${h(p.observacionesRevision)}</div>` : ''}
      <div class="acciones">
        ${enviable && ['EDITOR', 'SUPER_USUARIO'].includes(usuario.rol) ? `<button class="boton boton-amarillo boton-peque" type="button" data-enviar="${h(p.palabraId)}">Enviar a revisión</button>` : ''}
        <a class="boton boton-borde boton-peque" href="#palabras">Editar</a>
        <button class="boton boton-borde boton-peque" type="button" data-historial="${h(p.palabraId)}">Historial</button>
      </div>
    </article>`;
}

async function verHistorial(id) {
  const historial = await App.request(`/api/editorial/palabras/${encodeURIComponent(id)}/historial`);
  mostrarDialogo('Historial de cambios', historial.length
    ? `<ul class="lista">${historial.map(r => `
        <li><div class="lista-texto"><strong>${h(r.accion.replaceAll('_', ' '))}</strong>
        <small>${h(r.usuarioCorreo)} (${h(r.usuarioRol)}) · ${fecha(r.fecha)}</small>
        ${r.observaciones ? `<small>${h(r.observaciones)}</small>` : ''}</div>
        ${r.estadoNuevo ? estadoChip(r.estadoNuevo) : ''}</li>`).join('')}</ul>`
    : vacio('Esta palabra no tiene historial editorial (registro anterior al flujo de revisión).'));
}

// =====================================================================
// PROPUESTAS TERRITORIALES (EDITOR propone)
// =====================================================================

async function renderPropuestas(contenedor, sub) {
  // «Gestionar pueblos» y «Gestionar territorios» abren el mismo formulario con
  // el tipo de propuesta ya elegido.
  const tipoInicial = {pueblo: 'PUEBLO', territorio: 'DEPARTAMENTO', lengua: 'LENGUA'}[sub] || 'RELACION';
  const titulo = {pueblo: 'Gestionar pueblos', territorio: 'Gestionar territorios', lengua: 'Proponer cambios en lenguas'}[sub] || 'Proponer cambios territoriales';
  contenedor.innerHTML = encabezado(titulo,
      'Propón correcciones o nuevos datos de departamentos, pueblos, lenguas o relaciones territoriales. Un administrador las revisa antes de aplicarlas en los catálogos.') + `
    <div class="rejilla">
      <section class="bloque">
        <h2>Nueva propuesta</h2>
        <form class="formulario" id="propuestaFormulario">
          <div class="campo"><label for="pTipo">Tipo</label>
            <select id="pTipo" name="tipo" required>
              <option value="RELACION">Relación territorial (departamento · pueblo · lengua)</option>
              <option value="PUEBLO">Pueblo o comunidad</option>
              <option value="LENGUA">Lengua</option>
              <option value="DEPARTAMENTO">Departamento</option>
            </select></div>
          <div class="campo"><label for="pDescripcion">Descripción del cambio</label>
            <textarea id="pDescripcion" name="descripcion" required maxlength="3000"></textarea></div>
          <div class="fila">
            <div class="campo"><label for="pFuente">Fuente</label><input id="pFuente" name="fuenteNombre" maxlength="300"></div>
            <div class="campo"><label for="pUrl">URL de la fuente</label><input id="pUrl" name="fuenteUrl" type="url" maxlength="1000"></div>
          </div>
          <div class="acciones"><button class="boton boton-principal" type="submit">Enviar propuesta</button></div>
        </form>
      </section>
      <section class="bloque"><h2>${usuario.rol === 'EDITOR' ? 'Mis propuestas' : 'Propuestas registradas'}</h2><div id="listaPropuestas"></div></section>
    </div>`;

  const cargar = async () => {
    const propuestas = await App.request('/api/editorial/propuestas-territoriales');
    document.getElementById('listaPropuestas').innerHTML = propuestas.length ? `<ul class="lista">${propuestas.map(p => `
      <li><div class="lista-texto"><strong>${h(p.tipo)}</strong><small>${h(p.descripcion)}</small>
      <small>${fecha(p.fechaPropuesta)}${p.revisadoPor ? ` · revisada por ${h(p.revisadoPor)}` : ''}</small>
      ${p.observacionesRevision ? `<small>Observaciones: ${h(p.observacionesRevision)}</small>` : ''}</div>
      ${estadoChip(p.estado)}</li>`).join('')}</ul>` : vacio('Aún no hay propuestas.');
  };
  document.getElementById('pTipo').value = tipoInicial;
  document.getElementById('propuestaFormulario').addEventListener('submit', async event => {
    event.preventDefault();
    try {
      await App.request('/api/editorial/propuestas-territoriales', {method: 'POST', body: JSON.stringify(datosFormulario(event.target))});
      event.target.reset();
      document.getElementById('pTipo').value = tipoInicial;
      App.toast('Propuesta enviada para revisión.');
      await cargar();
    } catch (error) {
      App.toast(error.message);
    }
  });
  await cargar();
}

// =====================================================================
// APROBACIONES (ADMINISTRADOR, SUPER_USUARIO)
// =====================================================================

async function renderAprobaciones(contenedor) {
  contenedor.innerHTML = encabezado('Solicitudes y flujo',
      'Aprueba o rechaza el contenido enviado a revisión y las propuestas territoriales. No puedes revisar contenido en el que participaste; para rechazar debes escribir observaciones.') + `
    <div id="zonaAprobaciones">
      <section class="bloque"><h2>Contenido en revisión</h2><div id="listaRevision"></div></section>
      <section class="bloque"><h2>Propuestas territoriales</h2><div id="listaPropuestasRevision"></div></section>
    </div>`;

  const cargarPalabras = async () => {
    const palabras = await App.request('/api/editorial/palabras?estado=EN_REVISION');
    document.getElementById('listaRevision').innerHTML = palabras.length ? palabras.map(p => `
      <article class="tarjeta-revision" data-palabra="${h(p.palabraId)}">
        <header><h3>${h(p.espanol)}</h3>${estadoChip(p.estado)}</header>
        <div class="meta"><span>Lengua: ${h(p.lengua)}</span><span>Creado por: ${h(p.creadoPor || '—')}</span>
          <span>Modificado por: ${h(p.modificadoPor || '—')} · ${fecha(p.fechaModificacion)}</span></div>
        <div class="detalle-palabra hidden" data-detalle></div>
        <div class="campo"><label>Observaciones de revisión</label><textarea data-observaciones maxlength="2000" placeholder="Obligatorias para rechazar"></textarea></div>
        <div class="acciones">
          <button class="boton boton-principal boton-peque" type="button" data-decision="APROBAR">Aprobar y publicar</button>
          <button class="boton boton-peligro boton-peque" type="button" data-decision="RECHAZAR">Rechazar</button>
          <button class="boton boton-borde boton-peque" type="button" data-ver>Ver contenido</button>
          <button class="boton boton-borde boton-peque" type="button" data-historial="${h(p.palabraId)}">Historial</button>
        </div>
      </article>`).join('') : vacio('No hay contenido esperando revisión.');
  };

  const cargarPropuestas = async () => {
    const propuestas = await App.request('/api/editorial/propuestas-territoriales');
    const ordenadas = [...propuestas].sort((a, b) => (a.estado === 'PENDIENTE' ? -1 : 0) - (b.estado === 'PENDIENTE' ? -1 : 0));
    document.getElementById('listaPropuestasRevision').innerHTML = ordenadas.length ? ordenadas.map(p => `
      <article class="tarjeta-revision" data-propuesta="${h(p.id)}">
        <header><h3>${h(p.tipo)}</h3>${estadoChip(p.estado)}</header>
        <p style="margin:0">${h(p.descripcion)}</p>
        <div class="meta"><span>Propuesta por: ${h(p.propuestoPor)} · ${fecha(p.fechaPropuesta)}</span>
          ${p.fuenteNombre || p.fuenteUrl ? `<span>Fuente: ${h(p.fuenteNombre || '')} ${p.fuenteUrl ? `<a href="${h(p.fuenteUrl)}" target="_blank" rel="noopener noreferrer">${h(p.fuenteUrl)}</a>` : ''}</span>` : ''}
          ${p.revisadoPor ? `<span>Revisada por: ${h(p.revisadoPor)}</span>` : ''}</div>
        ${p.estado === 'PENDIENTE' ? `
          <div class="campo"><label>Observaciones</label><textarea data-observaciones maxlength="2000" placeholder="Obligatorias para rechazar"></textarea></div>
          <div class="acciones">
            <button class="boton boton-principal boton-peque" type="button" data-decision-propuesta="APROBAR">Aprobar</button>
            <button class="boton boton-peligro boton-peque" type="button" data-decision-propuesta="RECHAZAR">Rechazar</button>
          </div>` : (p.observacionesRevision ? `<small>Observaciones: ${h(p.observacionesRevision)}</small>` : '')}
      </article>`).join('') : vacio('No hay propuestas territoriales.');
  };

  document.getElementById('zonaAprobaciones').addEventListener('click', async event => {
    const tarjeta = event.target.closest('.tarjeta-revision');
    if (!tarjeta) return;
    const observaciones = tarjeta.querySelector('[data-observaciones]')?.value.trim() || null;

    const historial = event.target.closest('[data-historial]');
    if (historial) return verHistorial(historial.dataset.historial);

    if (event.target.closest('[data-ver]')) {
      const detalle = tarjeta.querySelector('[data-detalle]');
      if (!detalle.classList.contains('hidden')) return detalle.classList.add('hidden');
      const p = await App.request(`/api/diccionario/palabras/${tarjeta.dataset.palabra}`);
      detalle.innerHTML = `<strong>Significado:</strong> ${h(p.significado)}<br>
        <strong>Traducciones:</strong> ${h((p.traducciones || []).map(t => t.traduccion).join(', ') || '—')}<br>
        <strong>Ejemplos:</strong> ${h((p.ejemplos || []).join(' · ') || '—')}<br>
        <strong>Pueblo o comunidad:</strong> ${h(p.puebloComunidad || '—')} · <strong>Región:</strong> ${h(p.region || '—')}`;
      return detalle.classList.remove('hidden');
    }

    const decision = event.target.closest('[data-decision]');
    const decisionPropuesta = event.target.closest('[data-decision-propuesta]');
    if (!decision && !decisionPropuesta) return;
    const valor = decision ? decision.dataset.decision : decisionPropuesta.dataset.decisionPropuesta;
    if (valor === 'RECHAZAR' && !observaciones) {
      App.toast('Escribe las observaciones de revisión para rechazar.');
      tarjeta.querySelector('[data-observaciones]')?.focus();
      return;
    }
    try {
      if (decision) {
        await App.request(`/api/editorial/palabras/${tarjeta.dataset.palabra}/revision`, {
          method: 'POST', body: JSON.stringify({decision: valor, observaciones})
        });
        App.toast(valor === 'APROBAR' ? 'Contenido aprobado y publicado.' : 'Contenido devuelto con observaciones.');
        await cargarPalabras();
      } else {
        await App.request(`/api/editorial/propuestas-territoriales/${tarjeta.dataset.propuesta}/revision`, {
          method: 'PATCH', body: JSON.stringify({decision: valor, observaciones})
        });
        App.toast(valor === 'APROBAR' ? 'Propuesta aprobada.' : 'Propuesta rechazada.');
        await cargarPropuestas();
      }
    } catch (error) {
      App.toast(error.message);
    }
  });

  await Promise.all([cargarPalabras(), cargarPropuestas()]);
}

// =====================================================================
// CUENTAS (ADMINISTRADOR limitado, SUPER_USUARIO)
// =====================================================================

async function renderCuentas(contenedor, gestion) {
  const cuentas = await App.request('/api/admin/cuentas');
  const esSuper = usuario.rol === 'SUPER_USUARIO';
  const porRol = cuentas.reduce((acc, c) => ({...acc, [c.rol]: (acc[c.rol] || 0) + 1}), {});

  contenedor.innerHTML = encabezado(gestion ? 'Cuentas' : 'Usuarios',
      esSuper
        ? 'Como superusuario gestionas todas las cuentas. La creación de cuentas y la asignación de roles administrativos se hace en «Usuarios y permisos».'
        : 'Como administrador gestionas solo cuentas USUARIO y EDITOR. No puedes modificar tu propia cuenta ni asignar roles administrativos.',
      esSuper ? '<a class="boton boton-principal" href="#usuarios">Usuarios y permisos</a>' : '') + `
    <section class="estadisticas">
      ${Object.entries(porRol).map(([rol, total]) => `<div class="estadistica"><span>${h(ROL_NOMBRE[rol] || rol)}</span><strong>${total}</strong></div>`).join('')}
      <div class="estadistica"><span>Inactivas</span><strong>${cuentas.filter(c => !c.activo).length}</strong></div>
    </section>
    <section class="bloque">
      <div class="acciones" style="margin-bottom:12px"><div class="campo" style="flex:1"><label for="filtroCuentas">Buscar</label><input id="filtroCuentas" placeholder="Nombre o correo"></div></div>
      <div class="tabla-envoltura"><table>
        <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Estado</th><th>Registro</th>${gestion ? '<th>Acciones</th>' : ''}</tr></thead>
        <tbody id="tablaCuentas"></tbody>
      </table></div>
    </section>`;

  const gestionable = c => c.correo.toLowerCase() !== usuario.correo.toLowerCase()
    && c.rol !== 'SUPER_USUARIO' && (esSuper || ['USUARIO', 'EDITOR'].includes(c.rol));

  const pintar = () => {
    const filtro = document.getElementById('filtroCuentas').value.trim().toLowerCase();
    const filas = cuentas.filter(c => !filtro || `${c.nombre} ${c.correo}`.toLowerCase().includes(filtro));
    document.getElementById('tablaCuentas').innerHTML = filas.map(c => `
      <tr data-cuenta="${h(c.id)}">
        <td>${h(c.nombre)}</td><td>${h(c.correo)}</td><td>${h(c.rol)}</td>
        <td>${estadoChip(c.activo ? 'ACTIVA' : 'INACTIVA')}</td><td><small>${fecha(c.fechaRegistro)}</small></td>
        ${gestion ? `<td>${gestionable(c) ? `<div class="acciones">
            ${['USUARIO', 'EDITOR'].includes(c.rol) ? `<select data-rol aria-label="Rol de ${h(c.nombre)}">
              ${['USUARIO', 'EDITOR'].map(r => `<option value="${r}" ${r === c.rol ? 'selected' : ''}>${r}</option>`).join('')}
            </select><button class="boton boton-borde boton-peque" type="button" data-guardar-rol>Cambiar rol</button>` : ''}
            <button class="boton ${c.activo ? 'boton-peligro' : 'boton-principal'} boton-peque" type="button" data-activo="${!c.activo}">${c.activo ? 'Desactivar' : 'Activar'}</button>
          </div>` : `<small>${c.correo.toLowerCase() === usuario.correo.toLowerCase() ? 'Tu cuenta' : 'Gestión reservada'}</small>`}</td>` : ''}
      </tr>`).join('') || `<tr><td colspan="6">${vacio('Sin resultados.')}</td></tr>`;
  };

  document.getElementById('filtroCuentas').addEventListener('input', pintar);
  document.getElementById('tablaCuentas').addEventListener('click', async event => {
    const fila = event.target.closest('[data-cuenta]');
    if (!fila) return;
    const id = fila.dataset.cuenta;
    try {
      let actualizada = null;
      if (event.target.closest('[data-guardar-rol]')) {
        const rol = fila.querySelector('[data-rol]').value;
        actualizada = await App.request(`/api/admin/cuentas/${id}/rol`, {method: 'PATCH', body: JSON.stringify({rol})});
        App.toast('Rol actualizado.');
      }
      const activo = event.target.closest('[data-activo]');
      if (activo) {
        if (activo.dataset.activo === 'false' && !await confirmar({titulo: 'Confirmar desactivación',
            texto: '¿Está seguro de desactivar la cuenta del usuario seleccionado? El usuario no podrá iniciar sesión hasta que se reactive.',
            boton: 'Desactivar'})) return;
        actualizada = await App.request(`/api/admin/cuentas/${id}/estado`, {method: 'PATCH', body: JSON.stringify({activo: activo.dataset.activo === 'true'})});
        App.toast(actualizada.activo ? 'Cuenta activada.' : 'Cuenta desactivada.');
      }
      if (actualizada) {
        const indice = cuentas.findIndex(c => String(c.id) === String(id));
        cuentas[indice] = actualizada;
        pintar();
      }
    } catch (error) {
      App.toast(error.message);
    }
  });
  pintar();
}

// =====================================================================
// USUARIOS Y PERMISOS (SUPER_USUARIO) — vista propia del panel de Alexis
// Usa /api/usuarios (solo SUPER_USUARIO en el backend). Cada operación queda
// registrada automáticamente en la auditoría del sistema.
// =====================================================================

const ROLES_ADMINISTRATIVOS = ['ADMINISTRADOR', 'SUPER_USUARIO'];
const ROL_RESUMEN = {
  USUARIO: 'Consulta el diccionario, guarda favoritos e historial y descarga fichas PDF.',
  EDITOR: 'Crea y edita contenido, lo envía a revisión y propone datos territoriales.',
  ADMINISTRADOR: 'Aprueba contenido, gestiona catálogos y administra cuentas USUARIO y EDITOR.',
  SUPER_USUARIO: 'Control total: usuarios y roles, configuración crítica, respaldos y auditoría completa.'
};
const estadoCuenta = u => u.eliminado ? 'ELIMINADA' : u.activo ? 'ACTIVA' : 'INACTIVA';
const etiquetaEstado = {ACTIVA: 'Activa', INACTIVA: 'Inactiva', ELIMINADA: 'Eliminada'};
const chipEstadoCuenta = u => `<span class="estado estado-${estadoCuenta(u)}">${etiquetaEstado[estadoCuenta(u)]}</span>`;
const opcionesRol = actual => ROLES_ORDEN.map(r => `<option value="${r}" ${r === actual ? 'selected' : ''}>${h(ROL_NOMBRE[r])} (${r})</option>`).join('');
const correoValido = c => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(c);

async function renderUsuariosPermisos(contenedor, sub) {
  const pestana = sub === 'permisos' ? 'permisos' : 'usuarios';
  contenedor.innerHTML = encabezado('Usuarios y permisos',
      'Administra las cuentas del sistema, sus roles y su estado, y consulta los permisos asociados a cada rol.',
      pestana === 'usuarios' ? `<button class="boton boton-principal" type="button" id="nuevoUsuario">${icono('mas')}Nuevo usuario</button>` : '') + `
    <nav class="pestanas" aria-label="Secciones de usuarios y permisos">
      <a class="pestana ${pestana === 'usuarios' ? 'activa' : ''}" href="#usuarios">Usuarios</a>
      <a class="pestana ${pestana === 'permisos' ? 'activa' : ''}" href="#usuarios/permisos">Permisos por rol</a>
    </nav>
    <div id="usuariosContenido"></div>`;
  const destino = document.getElementById('usuariosContenido');
  if (pestana === 'permisos') {
    destino.innerHTML = `
      <div class="tarjetas-roles">${ROLES_ORDEN.map(r => `
        <section class="bloque tarjeta-rol">
          <h2>${icono(r === 'SUPER_USUARIO' ? 'corona' : r === 'ADMINISTRADOR' ? 'escudo' : r === 'EDITOR' ? 'lapiz' : 'perfil')}${h(ROL_NOMBRE[r])}</h2>
          <p>${h(ROL_RESUMEN[r])}</p>
          ${permisosDeRol(r)}
        </section>`).join('')}</div>
      <section class="bloque"><h2>${icono('escudo')}Matriz completa de permisos</h2>
        <p class="nota-grafico">Matriz aplicada en el backend: los permisos no se heredan entre roles y nadie puede elevar sus propios privilegios.</p>
        ${tablaPermisos()}</section>`;
    return;
  }
  return tablaUsuariosSuper(destino);
}

async function tablaUsuariosSuper(destino) {
  const POR_PAGINA = 10;
  let pagina = 0;
  let cuentas = [];
  let vigentes = [];

  destino.innerHTML = `
    <div id="resumenUsuarios"></div>
    <section class="bloque">
      <form class="filtros-auditoria" id="filtrosUsuarios" autocomplete="off">
        <div class="campo campo-ancho"><label for="uBuscar">Buscar</label>
          <input id="uBuscar" name="q" type="search" maxlength="120" placeholder="Nombre o correo"></div>
        <div class="campo"><label for="uRol">Rol</label>
          <select id="uRol" name="rol"><option value="">Todos</option>${ROLES_ORDEN.map(r => `<option value="${r}">${h(ROL_NOMBRE[r])}</option>`).join('')}</select></div>
        <div class="campo"><label for="uEstado">Estado</label>
          <select id="uEstado" name="estado"><option value="">Activas e inactivas</option>
            <option value="ACTIVO">Activas</option><option value="INACTIVO">Inactivas</option><option value="ELIMINADO">Eliminadas</option></select></div>
        <div class="filtros-acciones">
          <button class="boton boton-principal" type="submit">${icono('buscar')}Buscar</button>
          <button class="boton boton-borde" type="button" id="limpiarUsuarios">${icono('equis')}Limpiar filtros</button>
        </div>
      </form>
      <p class="auditoria-conteo" id="conteoUsuarios" aria-live="polite"></p>
      <div id="listaUsuarios">${vacio('Cargando usuarios…')}</div>
      <nav class="paginacion" id="paginacionUsuarios" aria-label="Paginación de usuarios"></nav>
    </section>`;
  const form = document.getElementById('filtrosUsuarios');

  const esPropia = u => u.correo.toLowerCase() === usuario.correo.toLowerCase();
  const superActivos = () => vigentes.filter(u => u.rol === 'SUPER_USUARIO' && u.activo).length;
  const ultimoSuper = u => u.rol === 'SUPER_USUARIO' && u.activo && superActivos() <= 1;

  async function cargarResumen() {
    const [todas, eliminadas] = await Promise.all([
      App.request('/api/usuarios'),
      App.request('/api/usuarios?estado=ELIMINADO')
    ]);
    vigentes = todas;
    const resumen = {
      activas: todas.filter(u => u.activo).length,
      inactivas: todas.filter(u => !u.activo).length,
      administrativas: todas.filter(u => ROLES_ADMINISTRATIVOS.includes(u.rol)).length,
      eliminadas: eliminadas.length,
      total: todas.length
    };
    document.getElementById('resumenUsuarios').innerHTML = estadisticas([
      ['total', 'Cuentas vigentes', 'personas', 'verde'],
      ['activas', 'Activas', 'exito', 'menta'],
      ['inactivas', 'Inactivas', 'candado', 'amarillo'],
      ['administrativas', 'Administradores y superusuarios', 'escudo', 'azul'],
      ['eliminadas', 'Eliminadas', 'papelera', 'rosa']
    ], resumen);
  }

  async function cargar() {
    const filtros = new URLSearchParams();
    new FormData(form).forEach((v, c) => { if (String(v).trim()) filtros.set(c, String(v).trim()); });
    try {
      cuentas = await App.request(`/api/usuarios?${filtros}`);
    } catch (error) {
      document.getElementById('listaUsuarios').innerHTML = vacio(`No se pudieron consultar los usuarios: ${error.message}`);
      return;
    }
    pagina = 0;
    pintar([...filtros.keys()].length > 0);
  }

  function pintar(conFiltros) {
    const totalPaginas = Math.max(1, Math.ceil(cuentas.length / POR_PAGINA));
    pagina = Math.min(pagina, totalPaginas - 1);
    const visibles = cuentas.slice(pagina * POR_PAGINA, (pagina + 1) * POR_PAGINA);
    document.getElementById('conteoUsuarios').textContent = cuentas.length
      ? `${cuentas.length} ${cuentas.length === 1 ? 'cuenta encontrada' : 'cuentas encontradas'}.` : '';
    document.getElementById('listaUsuarios').innerHTML = cuentas.length ? `
      <div class="tabla-envoltura"><table class="tabla-auditoria tabla-usuarios">
        <thead><tr><th>Nombre completo</th><th>Correo electrónico</th><th>Rol</th><th>Estado</th><th>Fecha de registro</th><th>Acciones</th></tr></thead>
        <tbody>${visibles.map(u => {
          const propia = esPropia(u);
          const bloqueoSuper = ultimoSuper(u);
          const motivo = propia ? 'No puedes aplicar esta acción a tu propia cuenta.'
            : bloqueoSuper ? 'Es el único SUPER_USUARIO activo.' : '';
          const acciones = u.eliminado
            ? `<button class="boton boton-borde boton-peque" type="button" data-accion="detalle">Detalle</button>`
            : `<button class="boton boton-borde boton-peque" type="button" data-accion="detalle">Detalle</button>
               <button class="boton boton-borde boton-peque" type="button" data-accion="editar">${icono('lapiz')}Editar</button>
               <button class="boton boton-borde boton-peque" type="button" data-accion="rol" ${propia || bloqueoSuper ? `disabled title="${h(motivo)}"` : ''}>${icono('escudo')}Rol</button>
               ${u.activo
                 ? `<button class="boton boton-borde boton-peque" type="button" data-accion="desactivar" ${propia || bloqueoSuper ? `disabled title="${h(motivo)}"` : ''}>${icono('candado')}Desactivar</button>`
                 : `<button class="boton boton-aprobar boton-peque" type="button" data-accion="activar">${icono('exito')}Activar</button>`}
               <button class="boton boton-peligro boton-peque" type="button" data-accion="eliminar" ${propia || bloqueoSuper ? `disabled title="${h(motivo)}"` : ''}>${icono('papelera')}Eliminar</button>`;
          return `<tr data-id="${h(u.id)}" class="${u.eliminado ? 'fila-eliminada' : ''}">
            <td><strong>${h(u.nombre)}</strong>${propia ? ' <small class="etiqueta-propia">(tu cuenta)</small>' : ''}</td>
            <td>${h(u.correo)}</td>
            <td><span class="etiqueta-rol">${h(ROL_NOMBRE[u.rol] || u.rol)}</span></td>
            <td>${chipEstadoCuenta(u)}</td>
            <td class="celda-fecha">${fecha(u.fechaRegistro)}</td>
            <td><div class="acciones-tabla">${acciones}</div></td>
          </tr>`;
        }).join('')}</tbody>
      </table></div>`
      : vacio(conFiltros ? 'Ninguna cuenta coincide con los filtros seleccionados.' : 'No hay cuentas registradas.');
    document.getElementById('paginacionUsuarios').innerHTML = totalPaginas > 1 ? `
      <button class="boton boton-borde boton-peque" type="button" data-pagina="${pagina - 1}" ${pagina === 0 ? 'disabled' : ''}>Anterior</button>
      <span>Página ${pagina + 1} de ${totalPaginas}</span>
      <button class="boton boton-borde boton-peque" type="button" data-pagina="${pagina + 1}" ${pagina + 1 >= totalPaginas ? 'disabled' : ''}>Siguiente</button>` : '';
  }

  async function refrescar() {
    await cargarResumen();
    await cargar();
    resumenActual = null;
    actualizarAvisos();
  }

  // Ejecuta una operación y muestra el mensaje del backend si la rechaza.
  async function ejecutar(operacion, exito) {
    try {
      await operacion();
      App.toast(exito);
      await refrescar();
      return true;
    } catch (error) {
      App.toast(error.message);
      return false;
    }
  }

  let espera;
  form.addEventListener('submit', event => { event.preventDefault(); cargar(); });
  form.addEventListener('change', event => { if (event.target.tagName === 'SELECT') cargar(); });
  document.getElementById('uBuscar').addEventListener('input', () => { clearTimeout(espera); espera = setTimeout(cargar, 350); });
  document.getElementById('limpiarUsuarios').addEventListener('click', () => { form.reset(); cargar(); });
  document.getElementById('paginacionUsuarios').addEventListener('click', event => {
    const boton = event.target.closest('[data-pagina]');
    if (!boton || boton.disabled) return;
    pagina = Number(boton.dataset.pagina);
    pintar(true);
  });
  document.getElementById('nuevoUsuario').addEventListener('click', () => formularioCrearUsuario(ejecutar));
  document.getElementById('listaUsuarios').addEventListener('click', async event => {
    const boton = event.target.closest('[data-accion]');
    if (!boton || boton.disabled) return;
    const u = cuentas.find(c => String(c.id) === boton.closest('[data-id]').dataset.id);
    if (!u) return;
    const accion = boton.dataset.accion;
    if (accion === 'detalle') return detalleUsuario(u);
    if (accion === 'editar') return formularioEditarUsuario(u, ejecutar);
    if (accion === 'rol') return formularioRolUsuario(u, ejecutar);
    if (accion === 'activar' || accion === 'desactivar') {
      const activar = accion === 'activar';
      const ok = await confirmar({
        titulo: activar ? 'Activar cuenta' : 'Desactivar cuenta',
        texto: activar
          ? `${u.nombre} (${u.correo}) podrá volver a iniciar sesión con su rol ${u.rol}.`
          : `${u.nombre} (${u.correo}) no podrá iniciar sesión y sus sesiones abiertas dejarán de ser válidas. Sus datos se conservan y la cuenta se puede reactivar.`,
        boton: activar ? 'Activar' : 'Desactivar',
        peligro: !activar
      });
      if (ok) await ejecutar(() => App.request(`/api/usuarios/${u.id}/estado`, {method: 'PATCH', body: JSON.stringify({activo: activar})}),
        activar ? 'Cuenta activada.' : 'Cuenta desactivada.');
      return;
    }
    if (accion === 'eliminar') return dialogoEliminarUsuario(u, ejecutar);
  });

  await cargarResumen();
  await cargar();
}

function formularioCrearUsuario(ejecutar) {
  mostrarDialogo('Nuevo usuario', `
    <form class="formulario" id="formNuevoUsuario" novalidate>
      <div class="campo"><label for="nuNombre">Nombre completo</label><input id="nuNombre" name="nombre" required minlength="3" maxlength="100"></div>
      <div class="campo"><label for="nuCorreo">Correo electrónico</label><input id="nuCorreo" name="correo" type="email" required maxlength="120"></div>
      <div class="fila">
        <div class="campo"><label for="nuClave">Contraseña inicial</label><input id="nuClave" name="contrasena" type="password" required minlength="6" maxlength="100" autocomplete="new-password"></div>
        <div class="campo"><label for="nuClave2">Confirmar contraseña</label><input id="nuClave2" type="password" required minlength="6" maxlength="100" autocomplete="new-password"></div>
      </div>
      <div class="campo"><label for="nuRol">Rol</label><select id="nuRol" name="rol">${opcionesRol('USUARIO')}</select></div>
      <p class="nota-grafico" id="nuRolResumen">${h(ROL_RESUMEN.USUARIO)}</p>
      <p class="form-error hidden" id="nuError" role="alert"></p>
      <div class="acciones"><button class="boton boton-principal" type="submit">Crear usuario</button>
        <button class="boton boton-borde" type="button" data-cerrar>Cancelar</button></div>
    </form>`);
  const formu = document.getElementById('formNuevoUsuario');
  document.getElementById('nuRol').addEventListener('change', e => { document.getElementById('nuRolResumen').textContent = ROL_RESUMEN[e.target.value]; });
  formu.querySelector('[data-cerrar]').addEventListener('click', () => document.getElementById('dialogo').close());
  formu.addEventListener('submit', async event => {
    event.preventDefault();
    const datos = datosFormulario(formu);
    const error = !datos.nombre || datos.nombre.length < 3 ? 'El nombre debe tener entre 3 y 100 caracteres.'
      : !datos.correo || !correoValido(datos.correo) ? 'Escribe un correo electrónico válido.'
      : !datos.contrasena || datos.contrasena.length < 6 ? 'La contraseña debe tener mínimo 6 caracteres.'
      : datos.contrasena !== document.getElementById('nuClave2').value ? 'Las contraseñas no coinciden.' : '';
    const aviso = document.getElementById('nuError');
    aviso.textContent = error;
    aviso.classList.toggle('hidden', !error);
    if (error) return;
    if (ROLES_ADMINISTRATIVOS.includes(datos.rol) && !await confirmar({
      titulo: 'Asignar rol administrativo',
      texto: `La nueva cuenta tendrá el rol ${datos.rol}: ${ROL_RESUMEN[datos.rol]} ¿Confirmas la asignación?`,
      boton: `Crear como ${ROL_NOMBRE[datos.rol]}`, peligro: false
    })) return;
    const boton = formu.querySelector('[type="submit"]');
    boton.disabled = true;
    const ok = await ejecutar(() => App.request('/api/usuarios', {method: 'POST', body: JSON.stringify(datos)}), 'Usuario creado.');
    if (ok) document.getElementById('dialogo').close(); else boton.disabled = false;
  });
}

function formularioEditarUsuario(u, ejecutar) {
  mostrarDialogo('Editar usuario', `
    <form class="formulario" id="formEditarUsuario" novalidate>
      <div class="campo"><label for="euNombre">Nombre completo</label><input id="euNombre" name="nombre" required minlength="3" maxlength="100" value="${h(u.nombre)}"></div>
      <div class="campo"><label for="euCorreo">Correo electrónico</label><input id="euCorreo" name="correo" type="email" required maxlength="120" value="${h(u.correo)}"></div>
      <p class="nota-grafico">El rol y el estado se cambian con sus propios botones. La contraseña no se muestra ni se modifica desde aquí.</p>
      <p class="form-error hidden" id="euError" role="alert"></p>
      <div class="acciones"><button class="boton boton-principal" type="submit">Guardar cambios</button>
        <button class="boton boton-borde" type="button" data-cerrar>Cancelar</button></div>
    </form>`);
  const formu = document.getElementById('formEditarUsuario');
  formu.querySelector('[data-cerrar]').addEventListener('click', () => document.getElementById('dialogo').close());
  formu.addEventListener('submit', async event => {
    event.preventDefault();
    const datos = datosFormulario(formu);
    const error = !datos.nombre || datos.nombre.length < 3 ? 'El nombre debe tener entre 3 y 100 caracteres.'
      : !datos.correo || !correoValido(datos.correo) ? 'Escribe un correo electrónico válido.' : '';
    const aviso = document.getElementById('euError');
    aviso.textContent = error;
    aviso.classList.toggle('hidden', !error);
    if (error) return;
    const cambios = {};
    if (datos.nombre !== u.nombre) cambios.nombre = datos.nombre;
    if (datos.correo.toLowerCase() !== u.correo.toLowerCase()) cambios.correo = datos.correo;
    if (!Object.keys(cambios).length) {
      App.toast('No hay cambios para guardar.');
      return;
    }
    const ok = await ejecutar(() => App.request(`/api/usuarios/${u.id}`, {method: 'PATCH', body: JSON.stringify(cambios)}), 'Usuario actualizado.');
    if (ok) document.getElementById('dialogo').close();
  });
}

function formularioRolUsuario(u, ejecutar) {
  mostrarDialogo('Cambiar rol', `
    <form class="formulario" id="formRolUsuario">
      <p><strong>${h(u.nombre)}</strong> · ${h(u.correo)}<br>Rol actual: <span class="etiqueta-rol">${h(ROL_NOMBRE[u.rol])}</span></p>
      <div class="campo"><label for="ruRol">Nuevo rol</label><select id="ruRol" name="rol">${opcionesRol(u.rol)}</select></div>
      <div id="ruPermisos">${permisosDeRol(u.rol)}</div>
      <p class="nota-grafico">Los roles ADMINISTRADOR y SUPER_USUARIO solo se asignan a cuentas activas. No se puede degradar al último SUPER_USUARIO activo.</p>
      <div class="acciones"><button class="boton boton-principal" type="submit">Guardar rol</button>
        <button class="boton boton-borde" type="button" data-cerrar>Cancelar</button></div>
    </form>`);
  const formu = document.getElementById('formRolUsuario');
  document.getElementById('ruRol').addEventListener('change', e => { document.getElementById('ruPermisos').innerHTML = permisosDeRol(e.target.value); });
  formu.querySelector('[data-cerrar]').addEventListener('click', () => document.getElementById('dialogo').close());
  formu.addEventListener('submit', async event => {
    event.preventDefault();
    const rol = document.getElementById('ruRol').value;
    if (rol === u.rol) {
      App.toast('La cuenta ya tiene ese rol.');
      return;
    }
    if (ROLES_ADMINISTRATIVOS.includes(rol) && !await confirmar({
      titulo: 'Asignar rol administrativo',
      texto: `${u.nombre} pasará de ${u.rol} a ${rol}: ${ROL_RESUMEN[rol]} ¿Confirmas el cambio?`,
      boton: 'Confirmar cambio de rol', peligro: false
    })) return;
    const ok = await ejecutar(() => App.request(`/api/usuarios/${u.id}/rol`, {method: 'PATCH', body: JSON.stringify({rol})}), `Rol actualizado a ${ROL_NOMBRE[rol]}.`);
    if (ok) document.getElementById('dialogo').close();
  });
}

function dialogoEliminarUsuario(u, ejecutar) {
  mostrarDialogo('Eliminar usuario', `
    <div class="aviso-registro aviso-peligro">${icono('papelera')}<span>Vas a eliminar la siguiente cuenta. Esta acción <strong>no se puede deshacer</strong> desde la interfaz.</span></div>
    <dl class="clave-valor">
      <dt>Nombre</dt><dd>${h(u.nombre)}</dd>
      <dt>Correo</dt><dd>${h(u.correo)}</dd>
      <dt>Rol</dt><dd>${h(ROL_NOMBRE[u.rol])}</dd>
      <dt>Estado</dt><dd>${chipEstadoCuenta(u)}</dd>
    </dl>
    <p class="nota">La eliminación es <strong>lógica</strong>: la cuenta no podrá iniciar sesión ni reactivarse, pero se conservan su historial, sus aportes y los registros de auditoría, para no romper las relaciones de la base de datos.</p>
    <form class="formulario" id="formEliminarUsuario">
      <div class="campo"><label for="elConfirmar">Para confirmar, escribe el correo de la cuenta</label>
        <input id="elConfirmar" autocomplete="off" placeholder="${h(u.correo)}"></div>
      <div class="acciones"><button class="boton boton-rojo" type="submit" disabled>${icono('papelera')}Eliminar definitivamente</button>
        <button class="boton boton-borde" type="button" data-cerrar>Cancelar</button></div>
    </form>`);
  const formu = document.getElementById('formEliminarUsuario');
  const boton = formu.querySelector('[type="submit"]');
  document.getElementById('elConfirmar').addEventListener('input', e => {
    boton.disabled = e.target.value.trim().toLowerCase() !== u.correo.toLowerCase();
  });
  formu.querySelector('[data-cerrar]').addEventListener('click', () => document.getElementById('dialogo').close());
  formu.addEventListener('submit', async event => {
    event.preventDefault();
    if (boton.disabled) return;
    boton.disabled = true;
    const ok = await ejecutar(() => App.request(`/api/usuarios/${u.id}`, {method: 'DELETE'}), 'Cuenta eliminada. Su historial se conserva.');
    if (ok) document.getElementById('dialogo').close(); else boton.disabled = false;
  });
}

async function detalleUsuario(u) {
  const correo = encodeURIComponent(u.correo);
  mostrarDialogo('Detalle del usuario', `
    <dl class="clave-valor">
      <dt>Nombre completo</dt><dd>${h(u.nombre)}</dd>
      <dt>Correo electrónico</dt><dd>${h(u.correo)}</dd>
      <dt>Rol</dt><dd><span class="etiqueta-rol">${h(ROL_NOMBRE[u.rol] || u.rol)}</span></dd>
      <dt>Estado</dt><dd>${chipEstadoCuenta(u)}</dd>
      <dt>Fecha de registro</dt><dd>${fecha(u.fechaRegistro)}</dd>
      ${u.eliminado ? `<dt>Fecha de eliminación</dt><dd>${fecha(u.fechaEliminacion)}</dd>` : ''}
    </dl>
    <h3 class="subtitulo-dialogo">Permisos de su rol</h3>
    ${permisosDeRol(u.rol)}
    <h3 class="subtitulo-dialogo">Cambios administrativos sobre la cuenta</h3>
    <div id="duCambios">${vacio('Cargando…')}</div>
    <a class="enlace-auditoria" href="#auditoria-sistema/modulo=USUARIOS&texto=${correo}">Ver en la auditoría del sistema ${icono('chevron')}</a>
    <h3 class="subtitulo-dialogo">Actividad realizada por la cuenta</h3>
    <div id="duActividad">${vacio('Cargando…')}</div>
    <a class="enlace-auditoria" href="#auditoria-sistema/usuario=${correo}">Ver toda su actividad ${icono('chevron')}</a>`);
  const listaCorta = registros => registros.length
    ? `<ul class="lista-actividad">${registros.map(r => `<li><span>${chipResultado(r)}</span>
        <span><strong>${h(r.tipoAccionEtiqueta)}:</strong> ${h(r.origen === 'MANUAL' ? r.titulo : r.descripcion)}${r.usuarioNombre ? ` · ${h(r.usuarioNombre)}` : ''}</span><small>${hace(r.fecha)}</small></li>`).join('')}</ul>`
    : vacio('Sin registros.');
  const [cambios, actividad] = await Promise.all([
    App.request(`/api/admin/auditoria?modulo=USUARIOS&texto=${correo}&tamano=5`).catch(() => null),
    App.request(`/api/admin/auditoria?usuario=${correo}&tamano=5`).catch(() => null)
  ]);
  const zonaCambios = document.getElementById('duCambios');
  const zonaActividad = document.getElementById('duActividad');
  if (zonaCambios) zonaCambios.innerHTML = cambios ? listaCorta(cambios.registros) : vacio('No se pudo consultar la auditoría.');
  if (zonaActividad) zonaActividad.innerHTML = actividad ? listaCorta(actividad.registros) : vacio('No se pudo consultar la auditoría.');
}

// =====================================================================
// MATRIZ DE PERMISOS
// =====================================================================

// Matriz aplicada en el backend (la consultan Kevin en «Roles y permisos» y
// Alexis en «Usuarios y permisos»). Valores: true = Sí, false = No, texto = parcial.
const ROLES_ORDEN = ['USUARIO', 'EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO'];
const MATRIZ_PERMISOS = [
  ['Consultar diccionario, buscar palabras y consultar fichas', true, true, true, true],
  ['Favoritos e historial personal', true, false, false, false],
  ['Crear y editar contenido', false, true, 'Sí (publicación directa)', true],
  ['Enviar a revisión', false, true, false, true],
  ['Aprobar o rechazar publicaciones', false, 'No (ni las propias)', 'Sí, salvo las propias', 'Sí, salvo las propias'],
  ['Gestionar catálogos territoriales y lenguas', false, 'Solo proponer', true, true],
  ['Usuarios y roles', false, false, 'Limitado: USUARIO y EDITOR', true],
  ['Configuración crítica y seguridad', false, false, false, true],
  ['Auditoría', false, false, 'Su alcance (sin acciones del SUPER_USUARIO)', 'Completa'],
  ['Respaldos', false, false, false, true],
  ['Descargar ficha PDF', true, false, false, false]
];
const celdaPermiso = v => v === true ? '<span class="si">Sí</span>' : v === false ? '<span class="no">No</span>' : `<span class="parcial">${h(v)}</span>`;
function tablaPermisos() {
  return `<div class="tabla-envoltura"><table>
      <thead><tr><th>Funcionalidad</th>${ROLES_ORDEN.map(r => `<th>${r}</th>`).join('')}</tr></thead>
      <tbody>${MATRIZ_PERMISOS.map(f => `<tr><td>${h(f[0])}</td>${f.slice(1).map(c => `<td>${celdaPermiso(c)}</td>`).join('')}</tr>`).join('')}</tbody>
    </table></div>`;
}
// Permisos de un rol concreto (detalle de usuario y cambio de rol).
function permisosDeRol(rol) {
  const i = ROLES_ORDEN.indexOf(rol) + 1;
  if (!i) return vacio('Rol no reconocido.');
  return `<ul class="lista-permisos">${MATRIZ_PERMISOS.map(f => `
    <li class="${f[i] === false ? 'permiso-no' : 'permiso-si'}">${icono(f[i] === false ? 'equis' : 'exito')}<span>${h(f[0])}${typeof f[i] === 'string' ? ` <small>(${h(f[i])})</small>` : ''}</span></li>`).join('')}</ul>`;
}

function renderPermisos(contenedor) {
  contenedor.innerHTML = encabezado('Roles y permisos autorizados',
      'Matriz aplicada en el backend. Los permisos no se heredan entre roles y un administrador no puede elevar sus propios privilegios.') + `
    <section class="bloque">${tablaPermisos()}</section>`;
}

// =====================================================================
// CONFIGURACION OPERATIVA (ADMINISTRADOR)
// =====================================================================

function renderOperativa(contenedor) {
  contenedor.innerHTML = encabezado('Configuración operativa',
      'Funciones operativas permitidas al administrador. La configuración crítica (seguridad, secretos y respaldos) está reservada al SUPER_USUARIO.') + `
    <section class="bloque">${accesos([
      ['✉', 'Moderación de sugerencias', 'Aprobar o descartar aportes de usuarios.', '/admin.html#sugerencias'],
      ['▦', 'Catálogos territoriales', 'Crear y corregir departamentos, pueblos y relaciones territoriales.', '#catalogos']
    ])}</section>`;
}

// =====================================================================
// CATALOGOS (ADMINISTRADOR, SUPER_USUARIO)
// =====================================================================

async function renderCatalogos(contenedor, sub) {
  const pestanas = [['departamentos', 'Departamentos'], ['pueblos', 'Pueblos y comunidades'], ['relaciones', 'Relaciones territoriales'], ['imagenes', 'Imágenes']];
  const activa = pestanas.some(([clave]) => clave === sub) ? sub : 'departamentos';
  contenedor.innerHTML = encabezado('Catálogos', 'Catálogos territoriales del diccionario. Los datos nuevos deben indicar su fuente documental.') + `
    <div class="pestanas">${pestanas.map(([clave, texto]) => `<a class="pestana ${clave === activa ? 'activa' : ''}" href="#catalogos/${clave}">${texto}</a>`).join('')}</div>
    <div id="catalogoContenido"></div>`;
  const destino = document.getElementById('catalogoContenido');
  if (activa === 'departamentos') return catalogoDepartamentos(destino);
  if (activa === 'pueblos') return catalogoPueblos(destino);
  if (activa === 'relaciones') return catalogoRelaciones(destino);
  return catalogoImagenes(destino);
}

async function catalogoDepartamentos(destino) {
  const [departamentos, regiones] = await Promise.all([
    App.request('/api/diccionario/departamentos/catalogo'),
    App.request('/api/diccionario/regiones-naturales')
  ]);
  destino.innerHTML = `
    <div class="rejilla">
      <section class="bloque"><h2>Departamentos (${departamentos.length})</h2><div class="tabla-envoltura"><table>
        <thead><tr><th>DANE</th><th>Nombre</th><th>Tipo</th><th>Regiones</th></tr></thead>
        <tbody>${departamentos.map(d => `<tr><td>${h(d.codigoDane || '—')}</td><td>${h(d.nombre)}</td>
          <td><small>${h(d.tipoEntidad === 'DISTRITO_CAPITAL' ? 'Distrito capital' : 'Departamento')}</small></td><td><small>${h(d.regiones.join(', '))}</small></td></tr>`).join('')}</tbody>
      </table></div></section>
      <section class="bloque"><h2>Registrar departamento</h2>
        <form class="formulario" id="formDepartamento">
          <div class="campo"><label for="dNombre">Nombre</label><input id="dNombre" name="nombre" required maxlength="120"></div>
          <div class="campo"><label for="dRegiones">Regiones naturales</label>
            <select id="dRegiones" name="regionIds" multiple required>${regiones.map(r => `<option value="${h(r.id)}">${h(r.nombre)}</option>`).join('')}</select></div>
          <div class="campo"><label for="dDescripcion">Descripción geográfica</label><textarea id="dDescripcion" name="descripcionGeografica" maxlength="3000"></textarea></div>
          <div class="acciones"><button class="boton boton-principal" type="submit">Registrar</button></div>
        </form></section>
    </div>`;
  document.getElementById('formDepartamento').addEventListener('submit', async event => {
    event.preventDefault();
    const datos = datosFormulario(event.target);
    datos.regionIds = [...document.getElementById('dRegiones').selectedOptions].map(o => Number(o.value));
    try {
      await App.request('/api/admin/departamentos', {method: 'POST', body: JSON.stringify(datos)});
      App.toast('Departamento registrado.');
      await catalogoDepartamentos(destino);
    } catch (error) {
      App.toast(error.message);
    }
  });
}

async function catalogoPueblos(destino) {
  const pueblos = await App.request('/api/diccionario/pueblos-comunidades/catalogo');
  destino.innerHTML = `
    <div class="rejilla">
      <section class="bloque"><h2>Pueblos y comunidades (${pueblos.length})</h2><div class="tabla-envoltura"><table>
        <thead><tr><th>Nombre</th><th>Tipo</th><th>Fuente</th></tr></thead>
        <tbody>${pueblos.map(p => `<tr><td>${h(p.nombre)}</td><td><small>${h(p.tipoDescripcion || '—')}</small></td>
          <td><small>${p.fuenteUrl ? `<a href="${h(p.fuenteUrl)}" target="_blank" rel="noopener noreferrer">${h(p.fuenteNombre || 'Fuente')}</a>` : h(p.fuenteNombre || '—')}</small></td></tr>`).join('')}</tbody>
      </table></div></section>
      <section class="bloque"><h2>Registrar pueblo o comunidad</h2>
        <form class="formulario" id="formPueblo">
          <div class="campo"><label for="puNombre">Nombre</label><input id="puNombre" name="nombre" required maxlength="120"></div>
          <div class="campo"><label for="puTipo">Tipo</label><select id="puTipo" name="tipo">
            <option value="PUEBLO_INDIGENA">Pueblo indígena</option>
            <option value="COMUNIDAD_LINGUISTICA">Comunidad lingüística</option>
            <option value="OTRA_COMUNIDAD_CULTURAL">Otra comunidad cultural</option></select></div>
          <div class="campo"><label for="puDescripcion">Descripción cultural</label><textarea id="puDescripcion" name="descripcionCultural" maxlength="5000"></textarea></div>
          <div class="fila">
            <div class="campo"><label for="puFuente">Fuente</label><input id="puFuente" name="fuenteNombre" maxlength="300"></div>
            <div class="campo"><label for="puUrl">URL de la fuente</label><input id="puUrl" name="fuenteUrl" type="url" maxlength="1000"></div>
          </div>
          <div class="acciones"><button class="boton boton-principal" type="submit">Registrar</button></div>
        </form></section>
    </div>`;
  document.getElementById('formPueblo').addEventListener('submit', async event => {
    event.preventDefault();
    try {
      await App.request('/api/admin/pueblos-comunidades', {method: 'POST', body: JSON.stringify(datosFormulario(event.target))});
      App.toast('Pueblo o comunidad registrado.');
      await catalogoPueblos(destino);
    } catch (error) {
      App.toast(error.message);
    }
  });
}

async function catalogoRelaciones(destino) {
  const [relaciones, departamentos, pueblos, lenguas] = await Promise.all([
    App.request('/api/diccionario/relaciones-territoriales'),
    App.request('/api/diccionario/departamentos/catalogo'),
    App.request('/api/diccionario/pueblos-comunidades/catalogo'),
    App.request('/api/diccionario/lenguas')
  ]);
  const opciones = lista => lista.map(x => `<option value="${h(x.id)}">${h(x.nombre)}</option>`).join('');
  destino.innerHTML = `
    <div class="rejilla">
      <section class="bloque"><h2>Relaciones (${relaciones.length})</h2><div class="tabla-envoltura"><table>
        <thead><tr><th>Departamento</th><th>Pueblo o comunidad</th><th>Lengua</th><th>Fuente</th></tr></thead>
        <tbody>${relaciones.map(r => `<tr><td>${h(r.departamento)}</td><td>${h(r.puebloComunidad)}</td><td>${h(r.lengua)}</td>
          <td><small>${r.fuenteUrl ? `<a href="${h(r.fuenteUrl)}" target="_blank" rel="noopener noreferrer">${h(r.fuenteNombre || 'Fuente')}</a>` : h(r.fuenteNombre || '—')}</small></td></tr>`).join('')}</tbody>
      </table></div></section>
      <section class="bloque"><h2>Registrar relación</h2>
        <form class="formulario" id="formRelacion">
          <div class="campo"><label for="rDep">Departamento</label><select id="rDep" name="departamentoId" required>${opciones(departamentos)}</select></div>
          <div class="campo"><label for="rPue">Pueblo o comunidad</label><select id="rPue" name="puebloComunidadId" required>${opciones(pueblos)}</select></div>
          <div class="campo"><label for="rLen">Lengua</label><select id="rLen" name="lenguaId" required>${opciones(lenguas)}</select></div>
          <div class="fila">
            <div class="campo"><label for="rFuente">Fuente</label><input id="rFuente" name="fuenteNombre" maxlength="300"></div>
            <div class="campo"><label for="rUrl">URL de la fuente</label><input id="rUrl" name="fuenteUrl" type="url" maxlength="1000"></div>
          </div>
          <div class="campo"><label for="rObs">Observaciones</label><textarea id="rObs" name="observaciones" maxlength="5000"></textarea></div>
          <div class="acciones"><button class="boton boton-principal" type="submit">Registrar</button></div>
        </form></section>
    </div>`;
  document.getElementById('formRelacion').addEventListener('submit', async event => {
    event.preventDefault();
    const datos = datosFormulario(event.target);
    ['departamentoId', 'puebloComunidadId', 'lenguaId'].forEach(c => { datos[c] = Number(datos[c]); });
    try {
      await App.request('/api/admin/relaciones-territoriales', {method: 'POST', body: JSON.stringify(datos)});
      App.toast('Relación territorial registrada.');
      await catalogoRelaciones(destino);
    } catch (error) {
      App.toast(error.message);
    }
  });
}

async function catalogoImagenes(destino, tipo = 'PUEBLO') {
  const elementos = await App.request(`/api/admin/catalogo/imagenes/${tipo}`);
  destino.innerHTML = `
    <section class="bloque">
      <div class="pestanas">
        <button class="pestana ${tipo === 'PUEBLO' ? 'activa' : ''}" type="button" data-tipo-imagen="PUEBLO">Pueblos</button>
        <button class="pestana ${tipo === 'REGION' ? 'activa' : ''}" type="button" data-tipo-imagen="REGION">Regiones</button>
      </div>
      <p class="nota">Solo se aceptan imágenes JPG, PNG o WEBP válidas y autorizadas, con su fuente o autoría.</p>
      ${elementos.map(e => `
        <div class="imagen-catalogo">
          ${e.imagenUrl ? `<img src="${h(e.imagenUrl)}" alt="${h(e.descripcion || e.nombre)}">` : '<div class="sin-imagen">Sin imagen</div>'}
          <form class="formulario" data-entidad="${h(e.entidadId)}">
            <strong>${h(e.nombre)}</strong>
            <div class="fila">
              <div class="campo"><label>Imagen</label><input type="file" name="imagen" accept="image/jpeg,image/png,image/webp" required></div>
              <div class="campo"><label>Descripción</label><input name="descripcion" maxlength="500" value="${h(e.descripcion)}"></div>
            </div>
            <div class="fila">
              <div class="campo"><label>Fuente o autoría</label><input name="fuenteNombre" maxlength="300" value="${h(e.fuenteNombre)}"></div>
              <div class="campo"><label>URL de la fuente</label><input name="fuenteUrl" type="url" maxlength="1000" value="${h(e.fuenteUrl)}"></div>
            </div>
            <div class="acciones"><button class="boton boton-borde boton-peque" type="submit">Subir imagen</button></div>
          </form>
        </div>`).join('') || vacio('No hay elementos en este catálogo.')}
    </section>`;
  destino.querySelectorAll('[data-tipo-imagen]').forEach(b => b.addEventListener('click', () => catalogoImagenes(destino, b.dataset.tipoImagen)));
  destino.querySelectorAll('form[data-entidad]').forEach(form => form.addEventListener('submit', async event => {
    event.preventDefault();
    try {
      await App.request(`/api/admin/catalogo/imagenes/${tipo}/${form.dataset.entidad}`, {method: 'POST', body: new FormData(form)});
      App.toast('Imagen guardada.');
      await catalogoImagenes(destino, tipo);
    } catch (error) {
      App.toast(error.message);
    }
  }));
}

// =====================================================================
// AUDITORIA Y REGISTROS (ADMINISTRADOR, SUPER_USUARIO)
// Datos reales del backend (/api/admin/auditoria). Los registros automaticos
// los genera el sistema y son de solo lectura; los registros manuales se
// identifican siempre como tales. El alcance por rol lo aplica el backend.
// =====================================================================

const hoyIso = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};
const fechaCorta = valor => {
  if (!valor) return '—';
  const [a, m, d] = String(valor).split('-').map(Number);
  return new Date(a, m - 1, d).toLocaleDateString('es-CO', {dateStyle: 'medium'});
};

// Kevin (ADMINISTRADOR): «Auditoría y registros», con su alcance limitado.
function renderAuditoria(contenedor, sub) {
  return moduloAuditoria(contenedor, sub, {
    titulo: 'Auditoría y registros',
    descripcion: 'Consulta y seguimiento de las actividades realizadas en el sistema.',
    nota: 'Como <strong>administrador</strong> consultas la actividad de usuarios, editores y administradores. Las acciones de las cuentas SUPER_USUARIO, la configuración crítica y los respaldos las supervisa el SUPER_USUARIO.',
    botonManual: 'boton-principal'
  });
}

// Alexis (SUPER_USUARIO): «Auditoría del sistema», supervisión general.
function renderAuditoriaSistema(contenedor, sub) {
  return moduloAuditoria(contenedor, sub, {
    titulo: 'Auditoría del sistema',
    descripcion: 'Supervisa las actividades generales del sistema: accesos, cuentas y roles, contenido, catálogos, configuración y respaldos.',
    nota: 'Como <strong>SUPER_USUARIO</strong> consultas todos los registros del sistema, incluidas las acciones de otros superusuarios, la configuración y los respaldos.',
    botonManual: 'boton-borde',
    supervision: true
  });
}

// Vistas rápidas de la supervisión (cada una aplica filtros reales).
const VISTAS_SUPERVISION = [
  ['Todo', {}],
  ['Inicios de sesión', {tipo: 'INICIO_SESION'}],
  ['Accesos denegados', {tipo: 'ACCESO_DENEGADO'}],
  ['Operaciones fallidas', {resultado: 'FALLIDO'}],
  ['Usuarios y roles', {modulo: 'USUARIOS'}],
  ['Flujo editorial', {modulo: 'FLUJO_EDITORIAL'}],
  ['Respaldos', {modulo: 'RESPALDOS'}],
  ['Configuración', {modulo: 'CONFIGURACION'}]
];

async function moduloAuditoria(contenedor, sub, cfg) {
  const opciones = await App.request('/api/admin/auditoria/opciones');
  const lista = valores => valores.map(o => `<option value="${h(o.valor)}">${h(o.etiqueta)}</option>`).join('');
  let pagina = 0;
  let hayRegistros = false;

  contenedor.innerHTML = encabezado(cfg.titulo, cfg.descripcion,
      `<button class="boton ${cfg.botonManual}" type="button" id="botonRegistroManual">${icono('mas')}Agregar registro manual</button>`) + `
    <div id="resumenAuditoria"></div>
    <p class="nota nota-auditoria">${icono('escudo')}<span>${cfg.nota}
      Los registros <strong>automáticos</strong> los genera el sistema al ejecutarse cada operación y no se pueden modificar ni eliminar.
      Los <strong>registros manuales</strong> son notas escritas por una persona y se muestran por separado.</span></p>
    ${cfg.supervision ? `
    <div class="rejilla-dos rejilla-supervision">
      <section class="bloque">
        <h2>${icono('flujo')}Vistas rápidas</h2>
        <div class="pestanas vistas-rapidas" id="vistasRapidas">${VISTAS_SUPERVISION.map(([t], i) =>
          `<button class="pestana ${i === 0 ? 'activa' : ''}" type="button" data-vista="${i}">${h(t)}</button>`).join('')}</div>
        <p class="nota-grafico">Cada vista aplica los filtros correspondientes sobre los registros reales.</p>
      </section>
      <section class="bloque">
        <h2>${icono('barras')}Actividad por módulo</h2>
        <div id="actividadModulos"></div>
      </section>
    </div>` : ''}
    <section class="bloque bloque-auditoria-tabla">
      <h2>${icono('buscar')}Consultar registros</h2>
      <form class="filtros-auditoria" id="filtrosAuditoria" autocomplete="off">
        <div class="campo campo-ancho"><label for="fUsuario">Usuario</label>
          <input id="fUsuario" name="usuario" type="search" maxlength="150" placeholder="Nombre o correo"></div>
        <div class="campo campo-ancho"><label for="fTexto">Buscar en la descripción</label>
          <input id="fTexto" name="texto" type="search" maxlength="150" placeholder="Correo afectado, palabra, ID…"></div>
        <div class="campo"><label for="fTipo">Acción</label>
          <select id="fTipo" name="tipo"><option value="">Todas</option>${lista(opciones.tiposAccion)}</select></div>
        <div class="campo"><label for="fModulo">Módulo</label>
          <select id="fModulo" name="modulo"><option value="">Todos</option>${lista(opciones.modulos)}</select></div>
        <div class="campo"><label for="fResultado">Resultado</label>
          <select id="fResultado" name="resultado"><option value="">Todos</option>${lista(opciones.resultados)}</select></div>
        <div class="campo"><label for="fOrigen">Tipo de registro</label>
          <select id="fOrigen" name="origen"><option value="">Todos</option>${lista(opciones.origenes)}</select></div>
        <div class="campo"><label for="fDesde">Fecha inicial</label><input id="fDesde" name="desde" type="date" max="${hoyIso()}"></div>
        <div class="campo"><label for="fHasta">Fecha final</label><input id="fHasta" name="hasta" type="date" max="${hoyIso()}"></div>
        <div class="filtros-acciones">
          <button class="boton boton-principal" type="submit">${icono('buscar')}Buscar</button>
          <button class="boton boton-borde" type="button" id="limpiarFiltros">${icono('equis')}Limpiar filtros</button>
        </div>
      </form>
      <p class="auditoria-conteo" id="conteoAuditoria" aria-live="polite"></p>
      <div id="tablaRegistrosAuditoria">${vacio('Cargando registros…')}</div>
      <nav class="paginacion" id="paginacionAuditoria" aria-label="Paginación de registros"></nav>
    </section>`;

  const form = document.getElementById('filtrosAuditoria');
  // Filtros iniciales desde la ruta, p. ej. #auditoria-sistema/usuario=correo (enlace desde un usuario).
  new URLSearchParams(sub || '').forEach((valor, clave) => {
    if (form.elements[clave]) form.elements[clave].value = valor;
  });

  async function cargarResumen() {
    const r = await App.request('/api/admin/auditoria/resumen');
    hayRegistros = r.registros > 0;
    document.getElementById('resumenAuditoria').innerHTML = estadisticas([
      ['registros', 'Registros disponibles', 'documento', 'verde', x => x.ultimaActividad ? `Último: ${hace(x.ultimaActividad)}` : 'Sin actividad aún'],
      ['usuariosConActividad', 'Usuarios con actividad', 'personas', 'azul'],
      ['exitosos', 'Acciones exitosas', 'exito', 'menta'],
      ['fallidos', 'Acciones fallidas', 'equis', 'rosa'],
      ['manuales', 'Registros manuales', 'lapiz', 'amarillo']
    ], r);
    const modulos = document.getElementById('actividadModulos');
    if (modulos) {
      const maximo = Math.max(1, ...r.porModulo.map(m => m.total));
      modulos.innerHTML = r.porModulo.length ? `<div class="barras">${r.porModulo.map(m => `
        <button class="barra-dato barra-boton" type="button" data-modulo="${h(m.modulo)}" title="Filtrar por ${h(m.etiqueta)}">
          <span>${h(m.etiqueta)}</span><div class="pista"><div class="relleno" style="width:${m.total / maximo * 100}%"></div></div><strong>${h(m.total)}</strong>
        </button>`).join('')}</div>` : vacio('Todavía no hay actividad registrada.');
    }
  }

  function filtrosActuales() {
    const datos = new URLSearchParams();
    new FormData(form).forEach((valor, clave) => {
      const limpio = String(valor).trim();
      if (limpio) datos.set(clave, limpio);
    });
    return datos;
  }

  async function cargarTabla() {
    const filtros = filtrosActuales();
    if (filtros.get('desde') && filtros.get('hasta') && filtros.get('hasta') < filtros.get('desde')) {
      App.toast('La fecha final no puede ser anterior a la fecha inicial.');
      return;
    }
    filtros.set('pagina', pagina);
    filtros.set('tamano', 15);
    const destino = document.getElementById('tablaRegistrosAuditoria');
    let datos;
    try {
      datos = await App.request(`/api/admin/auditoria?${filtros}`);
    } catch (error) {
      destino.innerHTML = vacio(`No se pudieron consultar los registros: ${error.message}`);
      return;
    }
    const conFiltros = [...filtrosActuales().keys()].length > 0;
    document.getElementById('conteoAuditoria').textContent = datos.total
      ? `${datos.total} ${datos.total === 1 ? 'registro encontrado' : 'registros encontrados'}${conFiltros ? ' con los filtros aplicados' : ''}.`
      : '';
    destino.innerHTML = datos.registros.length ? tablaRegistros(datos.registros)
      : vacio(conFiltros || hayRegistros
        ? 'Ningún registro coincide con los filtros seleccionados.'
        : 'Todavía no existen actividades registradas. Las acciones que se realicen en el sistema (inicios de sesión, cambios de contenido, revisiones, cambios de cuentas…) aparecerán aquí automáticamente.');
    const nav = document.getElementById('paginacionAuditoria');
    nav.innerHTML = datos.totalPaginas > 1 ? `
      <button class="boton boton-borde boton-peque" type="button" data-pagina="${pagina - 1}" ${pagina === 0 ? 'disabled' : ''}>Anterior</button>
      <span>Página ${pagina + 1} de ${datos.totalPaginas}</span>
      <button class="boton boton-borde boton-peque" type="button" data-pagina="${pagina + 1}" ${pagina + 1 >= datos.totalPaginas ? 'disabled' : ''}>Siguiente</button>` : '';
  }

  const marcarVista = indice => document.querySelectorAll('#vistasRapidas [data-vista]')
    .forEach(b => b.classList.toggle('activa', Number(b.dataset.vista) === indice));
  const buscar = () => { pagina = 0; cargarTabla(); };
  let espera;
  form.addEventListener('submit', event => { event.preventDefault(); marcarVista(-1); buscar(); });
  form.addEventListener('change', event => { if (event.target.tagName === 'SELECT' || event.target.type === 'date') { marcarVista(-1); buscar(); } });
  form.addEventListener('input', event => {
    if (event.target.type !== 'search') return;
    clearTimeout(espera);
    espera = setTimeout(() => { marcarVista(-1); buscar(); }, 400);
  });
  document.getElementById('limpiarFiltros').addEventListener('click', () => { form.reset(); marcarVista(0); buscar(); });
  document.getElementById('vistasRapidas')?.addEventListener('click', event => {
    const boton = event.target.closest('[data-vista]');
    if (!boton) return;
    form.reset();
    Object.entries(VISTAS_SUPERVISION[Number(boton.dataset.vista)][1]).forEach(([c, v]) => { form.elements[c].value = v; });
    marcarVista(Number(boton.dataset.vista));
    buscar();
  });
  document.getElementById('actividadModulos')?.addEventListener('click', event => {
    const boton = event.target.closest('[data-modulo]');
    if (!boton) return;
    form.reset();
    form.elements.modulo.value = boton.dataset.modulo;
    marcarVista(-1);
    buscar();
  });
  document.getElementById('paginacionAuditoria').addEventListener('click', event => {
    const boton = event.target.closest('[data-pagina]');
    if (!boton || boton.disabled) return;
    pagina = Number(boton.dataset.pagina);
    cargarTabla();
  });
  document.getElementById('tablaRegistrosAuditoria').addEventListener('click', event => {
    const boton = event.target.closest('[data-detalle]');
    if (boton) detalleAuditoria(boton.dataset.detalle);
  });
  document.getElementById('botonRegistroManual').addEventListener('click', () =>
    formularioRegistroManual(opciones.categoriasManuales, async () => { await cargarResumen(); buscar(); }));

  if (sub) marcarVista(-1);
  await cargarResumen();
  await cargarTabla();
}

function tablaRegistros(registros) {
  return `<div class="tabla-envoltura"><table class="tabla-auditoria tabla-registros">
    <thead><tr><th>Fecha y hora</th><th>Usuario</th><th>Rol</th><th>Acción</th><th>Módulo</th><th>Descripción</th><th>Resultado</th><th><span class="sr-only">Detalle</span></th></tr></thead>
    <tbody>${registros.map(r => {
      const manual = r.origen === 'MANUAL';
      return `<tr class="${manual ? 'fila-manual' : ''}">
        <td class="celda-fecha">${fecha(r.fecha)}</td>
        <td><strong class="celda-usuario">${h(r.usuarioNombre || r.usuarioCorreo || 'Sin sesión iniciada')}</strong>${r.usuarioNombre && r.usuarioCorreo ? `<small class="apagado">${h(r.usuarioCorreo)}</small>` : ''}</td>
        <td>${r.usuarioRol ? `<span class="etiqueta-rol">${h(ROL_NOMBRE[r.usuarioRol] || r.usuarioRol)}</span>` : '<span class="apagado">—</span>'}</td>
        <td>${h(r.tipoAccionEtiqueta)}</td>
        <td>${h(r.moduloEtiqueta)}</td>
        <td class="celda-descripcion">${manual ? `<strong>${h(r.titulo)}</strong><small>${h(r.categoriaEtiqueta)} · Fecha del evento: ${fechaCorta(r.fechaEvento)}</small>` : h(r.descripcion)}</td>
        <td>${chipResultado(r)}</td>
        <td><button class="boton boton-borde boton-peque" type="button" data-detalle="${h(r.id)}" aria-label="Ver detalle del registro ${h(r.id)}">Ver detalle</button></td>
      </tr>`;
    }).join('')}</tbody>
  </table></div>`;
}

async function detalleAuditoria(id) {
  let r;
  try {
    r = await App.request(`/api/admin/auditoria/${encodeURIComponent(id)}`);
  } catch (error) {
    App.toast(error.message);
    return;
  }
  const fila = (clave, valor) => valor === null || valor === undefined || valor === '' ? '' : `<dt>${h(clave)}</dt><dd>${valor}</dd>`;
  const persona = h(r.usuarioNombre || r.usuarioCorreo || 'Sin sesión iniciada');
  let cuerpo;
  if (r.origen === 'MANUAL') {
    cuerpo = `<p class="aviso-registro aviso-manual">${icono('lapiz')}<span><strong>Registro manual.</strong> Lo escribió ${persona}; no corresponde a una acción ejecutada automáticamente por el sistema.</span></p>
      <dl class="clave-valor">
        ${fila('Título', h(r.titulo))}
        ${fila('Categoría', h(r.categoriaEtiqueta))}
        ${fila('Fecha del evento', fechaCorta(r.fechaEvento))}
        ${fila('Descripción', h(r.descripcion))}
        ${fila('Observaciones', h(r.observaciones))}
        ${fila('Registrado por', `${persona}${r.usuarioCorreo ? ` · ${h(r.usuarioCorreo)}` : ''}`)}
        ${fila('Rol', h(ROL_NOMBRE[r.usuarioRol] || r.usuarioRol))}
        ${fila('Fecha de registro', fecha(r.fecha))}
      </dl>`;
  } else {
    cuerpo = `<p class="aviso-registro">${icono('escudo')}<span><strong>Registro automático</strong> generado por el sistema${r.fuente === 'HISTORIAL_ANTERIOR' ? ' (incorporado del historial que el sistema guardaba antes de este módulo)' : ''}. No se puede modificar ni eliminar.</span></p>
      <dl class="clave-valor">
        ${fila('Fecha y hora', fecha(r.fecha))}
        ${fila('Usuario responsable', persona)}
        ${fila('Correo', h(r.usuarioCorreo))}
        ${fila('Rol', h(ROL_NOMBRE[r.usuarioRol] || r.usuarioRol))}
        ${fila('Tipo de acción', h(r.tipoAccionEtiqueta))}
        ${fila('Módulo', h(r.moduloEtiqueta))}
        ${fila('Descripción', h(r.descripcion))}
        ${fila('Resultado', chipResultado(r))}
        ${fila('Motivo del fallo', h(r.motivo))}
        ${fila('Código de respuesta', h(r.codigoHttp))}
        ${fila('Elemento afectado', h(r.entidad))}
        ${fila('Operación', r.operacion ? `<code>${h(r.operacion)}</code>` : '')}
        ${fila('Número de registro', h(r.id))}
      </dl>`;
  }
  mostrarDialogo('Detalle del registro', cuerpo);
}

function formularioRegistroManual(categorias, alGuardar) {
  mostrarDialogo('Agregar registro manual', `
    <p class="aviso-registro aviso-manual">${icono('lapiz')}<span>Los registros manuales documentan hechos que no registra el sistema (incidencias, mantenimientos, reuniones…). Se mostrarán siempre como <strong>Registro manual</strong> con tu nombre y no se podrán editar ni eliminar.</span></p>
    <form class="formulario" id="formRegistroManual">
      <div class="campo"><label for="mTitulo">Título o nombre del registro</label><input id="mTitulo" name="titulo" required maxlength="150"></div>
      <div class="campo"><label for="mDescripcion">Descripción</label><textarea id="mDescripcion" name="descripcion" required maxlength="1000"></textarea></div>
      <div class="fila">
        <div class="campo"><label for="mCategoria">Categoría</label><select id="mCategoria" name="categoria" required>
          ${categorias.map(c => `<option value="${h(c.valor)}">${h(c.etiqueta)}</option>`).join('')}</select></div>
        <div class="campo"><label for="mFecha">Fecha</label><input id="mFecha" name="fecha" type="date" required max="${hoyIso()}" value="${hoyIso()}"></div>
      </div>
      <div class="campo"><label for="mObservaciones">Observaciones (opcional)</label><textarea id="mObservaciones" name="observaciones" maxlength="2000"></textarea></div>
      <div class="acciones"><button class="boton boton-principal" type="submit">Guardar registro manual</button>
        <button class="boton boton-borde" type="button" id="cancelarManual">Cancelar</button></div>
    </form>`);
  const dialogo = document.getElementById('dialogo');
  document.getElementById('cancelarManual').addEventListener('click', () => dialogo.close());
  document.getElementById('formRegistroManual').addEventListener('submit', async event => {
    event.preventDefault();
    const boton = event.target.querySelector('[type="submit"]');
    boton.disabled = true;
    try {
      await App.request('/api/admin/auditoria/manuales', {method: 'POST', body: JSON.stringify(datosFormulario(event.target))});
      dialogo.close();
      App.toast('Registro manual guardado.');
      await alGuardar();
    } catch (error) {
      App.toast(error.message);
      boton.disabled = false;
    }
  });
}

// =====================================================================
// SEGURIDAD, SISTEMA, RESPALDOS Y REPORTES
// =====================================================================

async function renderSeguridad(contenedor) {
  const esSuper = usuario.rol === 'SUPER_USUARIO';
  const [resumen, sistema] = await Promise.all([
    App.request('/api/panel/resumen'),
    esSuper ? App.request('/api/super/sistema') : Promise.resolve(null)
  ]);
  const politicas = [
    ['Autenticación con JWT', 'Cada petición privada requiere un token de sesión válido.'],
    ['Permisos verificados en el backend', 'Sin sesión: 401. Sin permiso: 403. Ocultar botones no es la única protección.'],
    ['Sin herencia automática de permisos', 'Favoritos, historial y fichas PDF son exclusivos del rol USUARIO.'],
    ['Revisión editorial', 'Nadie aprueba contenido que creó o modificó.'],
    ['Escalada de privilegios bloqueada', 'Un administrador no modifica superusuarios ni su propia cuenta.'],
    ['Secreto del microservicio de reportes', 'Se envía solo de servidor a servidor; nunca llega al navegador.']
  ];
  contenedor.innerHTML = encabezado(esSuper ? 'Seguridad' : 'Seguridad y control', 'Estado de los controles de acceso del sistema.') + `
    <section class="estadisticas">
      <div class="estadistica ${resumen.cuentasInactivas ? 'alerta' : ''}"><span>Cuentas inactivas</span><strong>${h(resumen.cuentasInactivas)}</strong></div>
      <div class="estadistica"><span>Registros de auditoría</span><strong>${h(resumen.registrosAuditoria)}</strong></div>
      ${sistema ? `<div class="estadistica ${sistema.tokenInternoConfigurado ? '' : 'alerta'}"><span>Token interno de reportes</span><strong style="font-size:20px">${sistema.tokenInternoConfigurado ? 'Configurado' : 'Sin configurar'}</strong></div>
      <div class="estadistica"><span>Duración de la sesión</span><strong>${h(sistema.jwtExpiracionMinutos)}<small> min</small></strong></div>` : ''}
    </section>
    <section class="bloque"><h2>Controles activos</h2><ul class="lista">
      ${politicas.map(([t, d]) => `<li><div class="lista-texto"><strong>${h(t)}</strong><small>${h(d)}</small></div>${estadoChip('ACTIVA')}</li>`).join('')}
    </ul>${esSuper ? '' : '<p class="nota">La configuración crítica de seguridad está reservada al SUPER_USUARIO.</p>'}</section>`;
}

async function renderSistema(contenedor) {
  const sistema = await App.request('/api/super/sistema');
  const etiquetas = {
    jwtExpiracionMinutos: 'Duración de la sesión (minutos)',
    microservicioReportesUrl: 'URL del microservicio de reportes',
    tokenInternoConfigurado: 'Token interno configurado (≥ 32 caracteres)',
    esquemaBaseDatos: 'Estrategia del esquema (Hibernate ddl-auto)',
    versionJava: 'Versión de Java'
  };
  contenedor.innerHTML = encabezado('Configuración', 'Configuración vigente del sistema (solo lectura). Los secretos nunca se muestran: se configuran mediante variables de entorno en el servidor.') + `
    <section class="bloque"><dl class="clave-valor">
      ${Object.entries(sistema).map(([clave, valor]) => `<dt>${h(etiquetas[clave] || clave)}</dt><dd>${typeof valor === 'boolean' ? (valor ? 'Sí' : 'No') : h(valor)}</dd>`).join('')}
    </dl></section>
    <p class="nota">Para cambiar estos valores, actualiza las variables de entorno (por ejemplo <strong>JWT_SECRET</strong> o <strong>MICROSERVICIO_REPORTES_TOKEN</strong>) y reinicia los servicios.</p>`;
}

function renderRespaldos(contenedor) {
  contenedor.innerHTML = encabezado('Respaldos', 'Exportación de solo lectura del catálogo y del diccionario.') + `
    <div class="rejilla">
      <section class="bloque">
        <h2>Respaldo del catálogo (JSON)</h2>
        <p>Incluye regiones, departamentos, pueblos y comunidades, lenguas, relaciones territoriales y palabras con traducciones y ejemplos.</p>
        <button class="boton boton-principal" type="button" id="descargarRespaldo">Descargar respaldo</button>
      </section>
      <section class="bloque">
        <h2>Respaldo completo de la base de datos</h2>
        <p class="nota">El respaldo completo de MySQL se realiza en el servidor con <strong>mysqldump</strong> (ver README). Por seguridad, la restauración no se ejecuta desde la web: es una operación destructiva que debe hacerse de forma controlada.</p>
      </section>
    </div>`;
  document.getElementById('descargarRespaldo').addEventListener('click', async event => {
    const boton = event.currentTarget;
    boton.disabled = true;
    try {
      const respuesta = await fetch('/api/super/respaldos/catalogo', {
        headers: {Authorization: `Bearer ${sessionStorage.getItem('authToken')}`}
      });
      if (!respuesta.ok) throw new Error(`Error ${respuesta.status}`);
      const archivo = await respuesta.blob();
      const nombre = /filename="([^"]+)"/.exec(respuesta.headers.get('content-disposition') || '')?.[1] || 'respaldo-catalogo.json';
      const enlace = document.createElement('a');
      enlace.href = URL.createObjectURL(archivo);
      enlace.download = nombre;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(enlace.href), 1000);
      App.toast('Respaldo descargado.');
    } catch (error) {
      App.toast(`No se pudo descargar el respaldo: ${error.message}`);
    } finally {
      boton.disabled = false;
    }
  });
}

async function renderReportes(contenedor) {
  const [resumen, palabras, propuestas] = await Promise.all([
    App.request('/api/panel/resumen'),
    App.request('/api/editorial/palabras'),
    App.request('/api/editorial/propuestas-territoriales')
  ]);
  const contar = (lista, clave) => lista.reduce((acc, x) => ({...acc, [x[clave]]: (acc[x[clave]] || 0) + 1}), {});
  const barras = (datos, etiquetas) => {
    const maximo = Math.max(1, ...Object.values(datos));
    return `<div class="barras">${Object.entries(etiquetas).map(([clave, texto]) => `
      <div class="barra-dato"><span>${h(texto)}</span><div class="pista"><div class="relleno" style="width:${((datos[clave] || 0) / maximo) * 100}%"></div></div><strong>${datos[clave] || 0}</strong></div>`).join('')}</div>`;
  };
  contenedor.innerHTML = encabezado('Reportes administrativos', 'Indicadores generales del sistema calculados con los datos registrados.') + `
    <div class="rejilla">
      <section class="bloque"><h2>Contenido por estado editorial</h2>
        ${barras(contar(palabras, 'estado'), {PUBLICADA: 'Publicadas', EN_REVISION: 'En revisión', BORRADOR: 'Borradores', RECHAZADA: 'Devueltas'})}</section>
      <section class="bloque"><h2>Usuarios por rol</h2>
        ${barras({USUARIO: resumen.usuarios - resumen.administradores - resumen.editores - resumen.superusuarios,
                  EDITOR: resumen.editores, ADMINISTRADOR: resumen.administradores, SUPER_USUARIO: resumen.superusuarios},
                 {USUARIO: 'Usuarios', EDITOR: 'Editores', ADMINISTRADOR: 'Administradores', SUPER_USUARIO: 'Superusuarios'})}</section>
      <section class="bloque"><h2>Propuestas territoriales</h2>
        ${barras(contar(propuestas, 'estado'), {PENDIENTE: 'Pendientes', APROBADA: 'Aprobadas', RECHAZADA: 'Rechazadas'})}</section>
      <section class="bloque"><h2>Catálogo</h2><dl class="clave-valor">
        <dt>Lenguas</dt><dd>${h(resumen.lenguas)}</dd>
        <dt>Pueblos y comunidades</dt><dd>${h(resumen.pueblosComunidades)}</dd>
        <dt>Departamentos</dt><dd>${h(resumen.departamentos)}</dd>
        <dt>Regiones naturales</dt><dd>${h(resumen.regionesNaturales)}</dd>
        <dt>Relaciones territoriales</dt><dd>${h(resumen.relacionesTerritoriales)}</dd>
      </dl></section>
    </div>`;
}
