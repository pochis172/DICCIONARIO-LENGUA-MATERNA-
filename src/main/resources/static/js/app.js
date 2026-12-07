let currentUser = null;
let currentResults = [];
let currentCategoryWords = [];
let activeCategory = null;
let categories = [];
let languages = [];
let communities = null;
let communityImages = [];
let regions = null;

const viewIds = {
  home: 'homeView',
  words: 'wordsView',
  categories: 'categoriesView',
  peoples: 'peoplesView',
  peoplesTerritories: 'peoplesTerritoriesView',
  regions: 'regionsView',
  territory: 'territoryView',
  search: 'searchResults',
  favorites: 'favoritesView',
  history: 'historyView'
};

const hashSections = {
  home: 'diccionario',
  words: 'palabras',
  categories: 'categorias',
  peoples: 'pueblos',
  peoplesTerritories: 'pueblos-territorios',
  regions: 'regiones',
  territory: 'territorio',
  favorites: 'favoritos',
  history: 'historial',
  search: 'diccionario'
};

document.addEventListener('DOMContentLoaded', async () => {
  currentUser = await App.setupNav();
  // El diccionario es un modulo privado: sin sesion se envia al inicio de sesion.
  if (!currentUser) {
    location.href = `/login.html?next=${encodeURIComponent(location.pathname + location.search + location.hash)}`;
    return;
  }
  // Favoritos e historial son funciones personales del rol USUARIO.
  document.body.classList.toggle('personal-disabled', currentUser.rol !== 'USUARIO');
  renderUserIdentity();
  bindNavigation();
  bindSearch();
  bindHistoryActions();

  await Promise.all([loadLanguages(), loadCategories(), loadRecent(), loadDirectoryOptions()]);

  const initialSearch = new URLSearchParams(location.search).get('buscar');
  if (initialSearch) {
    searchInput().value = initialSearch;
    await search();
    return;
  }

  const requestedSection = sectionFromHash(location.hash);
  showView(requestedSection, false);
});

function searchInput() {
  return document.getElementById('searchInput');
}

function sectionFromHash(hash) {
  const sections = {
    '#diccionario': 'home',
    '#palabras': 'words',
    '#categorias': 'categories',
    '#pueblos': 'peoples',
    '#pueblos-territorios': 'peoplesTerritories',
    '#regiones': 'regions',
    '#territorio': 'territory',
    '#favoritos': 'favorites',
    '#historial': 'history'
  };
  return sections[hash] || 'home';
}

function renderUserIdentity() {
  const roleNames = {
    USUARIO: 'Usuario',
    EDITOR: 'Editor',
    ADMINISTRADOR: 'Administrador',
    SUPER_USUARIO: 'Super usuario'
  };
  const name = currentUser?.nombre || 'Mi perfil';
  const role = roleNames[currentUser?.rol] || currentUser?.rol || '';
  const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map(part => part[0]).join('').toUpperCase() || 'DM';

  document.querySelectorAll('[data-profile-name]').forEach(element => {
    element.textContent = name;
  });
  document.querySelectorAll('[data-profile-role]').forEach(element => {
    element.textContent = role;
  });
  document.querySelectorAll('[data-profile-initials]').forEach(element => {
    element.textContent = initials;
  });
}

function bindNavigation() {
  document.querySelectorAll('[data-section-link]').forEach(button => {
    button.addEventListener('click', () => navigateToSection(button.dataset.sectionLink));
  });
  document.querySelectorAll('[data-go-section]').forEach(button => {
    button.addEventListener('click', () => navigateToSection(button.dataset.goSection));
  });

  const menuToggle = document.getElementById('mobileMenuToggle');
  const backdrop = document.getElementById('mobileBackdrop');
  menuToggle.addEventListener('click', () => {
    const isOpen = document.body.classList.toggle('menu-open');
    menuToggle.setAttribute('aria-expanded', String(isOpen));
    menuToggle.setAttribute('aria-label', isOpen ? 'Cerrar menú' : 'Abrir menú');
  });
  backdrop.addEventListener('click', closeMobileMenu);

  document.getElementById('clearSearch').addEventListener('click', clearSearch);
  searchInput().addEventListener('keydown', event => {
    if (event.key === 'Escape') clearSearch();
  });
}

function closeMobileMenu() {
  document.body.classList.remove('menu-open');
  const menuToggle = document.getElementById('mobileMenuToggle');
  menuToggle.setAttribute('aria-expanded', 'false');
  menuToggle.setAttribute('aria-label', 'Abrir menú');
}

function navigateToSection(name) {
  showView(name, true);
}

function showView(name, updateLocation = true) {
  if ((name === 'favorites' || name === 'history') && currentUser?.rol !== 'USUARIO') name = 'home';
  const viewId = viewIds[name] || viewIds.home;
  document.querySelectorAll('.app-view').forEach(view => {
    view.classList.toggle('is-active', view.id === viewId);
  });
  document.querySelectorAll('[data-section-link]').forEach(button => {
    button.classList.toggle('active', button.dataset.sectionLink === name);
  });

  if (updateLocation) {
    const url = new URL(location.href);
    if (name !== 'search') {
      resetSearchFields();
      url.searchParams.delete('buscar');
    }
    if (name === 'search') {
      if (searchInput().value.trim()) url.searchParams.set('buscar', searchInput().value.trim());
      else url.searchParams.delete('buscar');
    }
    history.replaceState(null, '', `${url.pathname}${url.search}#${hashSections[name] || 'diccionario'}`);
  }

  closeMobileMenu();
  if (name === 'words') loadWordsView();
  if (name === 'peoples') loadPeople();
  if (name === 'peoplesTerritories') loadPeoplesTerritories();
  if (name === 'regions') loadRegions();
  if (name === 'territory') loadTerritory();
  if (name === 'favorites') loadFavorites();
  if (name === 'history') loadHistory();
}

function resetSearchFields() {
  searchInput().value = '';
  document.getElementById('languageSelect').value = '';
  document.getElementById('categoryFilter').value = '';
}

function clearSearch() {
  resetSearchFields();
  document.getElementById('resultDetail').classList.add('hidden');
  document.getElementById('resultDetail').innerHTML = '';
  document.getElementById('resultList').innerHTML = '';
  currentResults = [];
  showView('home', true);
}

function bindSearch() {
  document.getElementById('searchForm').addEventListener('submit', event => {
    event.preventDefault();
    search();
  });
}

async function loadLanguages() {
  try {
    languages = await App.request('/api/diccionario/lenguas');
    const select = document.getElementById('languageSelect');
    select.innerHTML = '<option value="">Todas las lenguas</option>' + languages.map(language =>
      `<option value="${App.escapeHtml(language.id)}">${App.escapeHtml(language.nombre)}</option>`
    ).join('');
  } catch (error) {
    App.toast(`No se pudieron cargar las lenguas: ${error.message}`);
  }
}

async function loadCategories() {
  try {
    categories = await App.request('/api/diccionario/categorias');
    const categoryFilter = document.getElementById('categoryFilter');
    categoryFilter.innerHTML = '<option value="">Todas las categorías</option>' + categories.map(category =>
      `<option value="${App.escapeHtml(category)}">${App.escapeHtml(category)}</option>`
    ).join('');

    document.getElementById('categoryList').innerHTML = categories.length
      ? categories.map(category =>
        `<button class="category category-tile" type="button" data-category="${App.escapeHtml(category)}">${App.escapeHtml(category)}<span aria-hidden="true">→</span></button>`
      ).join('')
      : '<div class="empty">Aún no hay categorías registradas.</div>';
    document.querySelectorAll('[data-category]').forEach(button => {
      button.addEventListener('click', () => loadCategory(button.dataset.category));
    });
    document.getElementById('categoryStat').textContent = categories.length;
  } catch (error) {
    document.getElementById('categoryList').innerHTML = '<div class="empty">No se pudieron cargar las categorías.</div>';
    App.toast(`No se pudieron cargar las categorías: ${error.message}`);
  }
}

// Totales de inicio: catalogos territoriales completos (no solo los que tienen imagen).
async function loadCatalogStats() {
  const [peopleCatalog, naturalRegions] = await Promise.all([
    App.request('/api/diccionario/pueblos-comunidades/catalogo').catch(() => null),
    App.request('/api/diccionario/regiones-naturales').catch(() => null)
  ]);
  const peopleStat = document.getElementById('peopleStat');
  const regionStat = document.getElementById('regionStat');
  if (peopleStat && Array.isArray(peopleCatalog)) peopleStat.textContent = peopleCatalog.length;
  if (regionStat && Array.isArray(naturalRegions)) regionStat.textContent = naturalRegions.length;
}

async function loadDirectoryOptions() {
  try {
    const [peopleData, regionsData] = await Promise.all([
      App.request('/api/diccionario/catalogo/imagenes/PUEBLO'),
      App.request('/api/diccionario/catalogo/imagenes/REGION')
    ]);
    communityImages = Array.isArray(peopleData) ? peopleData : [];
    communities = communityImages.map(item => item.nombre);
    regions = Array.isArray(regionsData) ? regionsData : [];
    renderHomePeople();
    loadCatalogStats();
  } catch (error) {
    communities = [];
    communityImages = [];
    regions = [];
    renderHomePeople();
    App.toast(`No se pudieron cargar los catalogos con fotografia: ${error.message}`);
  }
}

function renderHomePeople() {
  const container = document.getElementById('homePeople');
  if (!container) return;
  if (!communityImages.length) {
    container.innerHTML = '<div class="empty">Aun no hay pueblos con fotografia publicada. El equipo editor puede incorporarlas desde la seccion de pueblos.</div>';
    return;
  }
  container.innerHTML = communityImages.slice(0, 6).map(item => `
    <article class="entity-card">
      <img class="entity-photo" src="${App.escapeHtml(item.imagenUrl)}" alt="Fotografia de ${App.escapeHtml(item.nombre)}" loading="lazy">
      <div class="entity-card-copy">
        <span class="detail-label">Pueblo o comunidad</span>
        <h2>${App.escapeHtml(item.nombre)}</h2>
        <p>${App.escapeHtml(item.descripcion || 'Ficha cultural en proceso de documentacion.')}</p>
        <button class="btn btn-outline btn-sm" type="button" data-home-people>Explorar pueblos</button>
      </div>
    </article>
  `).join('');
  container.querySelectorAll('[data-home-people]').forEach(button => {
    button.addEventListener('click', () => showView('peoples'));
  });
}

async function loadRecent() {
  try {
    const words = await App.request('/api/diccionario/palabras');
    const container = document.getElementById('recentWords');
    container.innerHTML = words.length
      ? words.map(wordCard).join('')
      : '<div class="empty">Aún no hay palabras registradas.</div>';
    bindWordActions(container, words);
  } catch (error) {
    document.getElementById('recentWords').innerHTML = '<div class="empty">No se pudieron cargar las palabras recientes.</div>';
    App.toast(`No se pudieron cargar las palabras recientes: ${error.message}`);
  }
}

async function fetchFilteredWords(filters) {
  const params = new URLSearchParams();
  Object.entries(filters).forEach(([key, value]) => {
    if (value !== null && value !== undefined && String(value).trim() !== '') {
      params.set(key, String(value));
    }
  });
  if (!params.size) throw new Error('Se requiere al menos un filtro para consultar palabras.');
  return App.request(`/api/diccionario/palabras?${params.toString()}`);
}

async function search() {
  const query = searchInput().value.trim();
  const languageId = document.getElementById('languageSelect').value;
  const category = document.getElementById('categoryFilter').value;
  const params = new URLSearchParams();
  if (query) params.set('q', query);
  if (languageId) params.set('lenguaId', languageId);
  if (category) params.set('categoria', category);

  if (!params.toString()) {
    clearSearch();
    return;
  }

  try {
    currentResults = await App.request(`/api/diccionario/palabras?${params.toString()}`);
    const label = [
      query && `“${query}”`,
      languageId && document.getElementById('languageSelect').selectedOptions[0]?.textContent,
      category
    ].filter(Boolean).join(' • ');
    document.getElementById('searchTitle').textContent = query ? `Resultados para “${query}”` : 'Resultados filtrados';
    document.getElementById('resultCount').textContent = currentResults.length
      ? `${currentResults.length} palabra(s)${label ? ` · ${label}` : ''}`
      : 'No encontramos palabras con esos filtros.';

    const detail = document.getElementById('resultDetail');
    detail.classList.add('hidden');
    detail.innerHTML = '';
    const list = document.getElementById('resultList');
    list.innerHTML = currentResults.length
      ? currentResults.map(wordCard).join('')
      : '<div class="empty">No hay resultados. Prueba con otros términos o filtros.</div>';
    bindWordActions(list, currentResults);
    showView('search', true);
    document.getElementById('searchResults').scrollIntoView({behavior: 'smooth', block: 'start'});
  } catch (error) {
    App.toast(`No se pudo completar la búsqueda: ${error.message}`);
  }
}

async function loadCategory(category) {
  activeCategory = category;
  document.querySelectorAll('[data-category]').forEach(button => {
    button.classList.toggle('active', button.dataset.category === category);
  });
  const results = document.getElementById('categoryResults');
  const wordsContainer = document.getElementById('categoryWords');
  const detail = document.getElementById('categoryDetail');
  document.getElementById('categoryTitle').textContent = category;
  document.getElementById('categoryDescription').textContent = `Palabras registradas en la categoría ${category}.`;
  document.getElementById('categoryCount').textContent = 'Cargando palabras…';
  detail.innerHTML = '<div class="empty detail-empty">Selecciona una palabra para consultar su ficha.</div>';
  wordsContainer.innerHTML = '';
  results.classList.remove('hidden');

  try {
    currentCategoryWords = await fetchFilteredWords({categoria: category});
    document.getElementById('categoryCount').textContent = currentCategoryWords.length
      ? `${currentCategoryWords.length} palabra(s)`
      : 'Sin palabras registradas';
    wordsContainer.innerHTML = currentCategoryWords.length
      ? currentCategoryWords.map(categoryWordCard).join('')
      : '<div class="empty">Aún no hay palabras en esta categoría.</div>';
    bindCategoryActions(wordsContainer, currentCategoryWords);
    if (currentCategoryWords.length) selectCategoryWord(currentCategoryWords[0]);
  } catch (error) {
    document.getElementById('categoryCount').textContent = 'No se pudieron cargar las palabras.';
    wordsContainer.innerHTML = '<div class="empty">No se pudieron cargar las palabras de esta categoría.</div>';
    App.toast(`No se pudieron cargar las palabras: ${error.message}`);
  }
}

function categoryWordCard(word) {
  const translation = App.firstTranslation(word);
  const language = word.traducciones?.[0]?.lengua || word.lengua?.nombre || 'Lengua no especificada';
  const audio = pronunciationAudio(word);
  return `<article class="category-word-row" data-word-id="${App.escapeHtml(word.id)}">
    <div class="category-word-heading">
      <button class="category-word-select" type="button" data-category-select="${App.escapeHtml(word.id)}" aria-pressed="false">
        <span class="category-word-spanish">${App.escapeHtml(word.espanol)}</span>
        <span class="category-word-translation">${App.escapeHtml(translation)}</span>
        <span class="category-word-language">${App.escapeHtml(language)}</span>
      </button>
      <button class="icon-btn ${word.favorito ? 'active' : ''}" type="button" data-fav="${App.escapeHtml(word.id)}" aria-label="Guardar ${App.escapeHtml(word.espanol)} en favoritos" title="Favorito">♡</button>
    </div>
    ${audio ? pronunciationControls(audio) : ''}
  </article>`;
}

function selectCategoryWord(word) {
  document.querySelectorAll('[data-category-select]').forEach(button => {
    const selected = button.dataset.categorySelect === String(word.id);
    button.setAttribute('aria-pressed', String(selected));
    button.closest('.category-word-row')?.classList.toggle('is-selected', selected);
  });
  const detail = document.getElementById('categoryDetail');
  detail.innerHTML = detailCard(word, true);
  bindCategoryActions(detail, [word]);
  enrichFicha(detail);
}

function detailCard(word, categoryContext = false) {
  const translationEntry = word.traducciones?.[0];
  const translation = App.firstTranslation(word);
  const language = translationEntry?.lengua || word.lengua?.nombre || 'Lengua no especificada';
  const examples = word.ejemplos?.length
    ? word.ejemplos.map(example => `<li>${App.escapeHtml(example)}</li>`).join('')
    : '<li class="muted">No hay ejemplos registrados.</li>';
  const community = word.puebloComunidad
    ? `<strong>${App.escapeHtml(word.puebloComunidad)}</strong>`
    : '<span class="muted">Sin asociación registrada.</span>';
  const region = word.region
    ? `<strong>${App.escapeHtml(word.region)}</strong>`
    : '<span class="muted">Sin asociación registrada.</span>';
  const pronunciation = categoryContext
    ? `<section class="pronunciation-section"><div><span class="detail-label">Audio</span><h3>Escuchar pronunciación</h3></div>${pronunciationAudio(word) ? pronunciationControls(pronunciationAudio(word)) : '<p class="upcoming-audio">Pronunciación próximamente disponible.</p>'}</section>`
    : '';
  const categoryAction = categoryContext
    ? ''
    : `<button class="btn btn-secondary btn-sm" type="button" data-browse-category="${App.escapeHtml(word.categoria)}">Explorar categoría</button>`;
  const pdfAction = categoryContext && currentUser?.rol === 'USUARIO'
    ? `<button class="btn btn-secondary btn-sm" type="button" data-download-pdf="${App.escapeHtml(word.id)}">Descargar ficha PDF</button>`
    : '';

  return `<article class="word-detail-card">
    <header class="word-detail-header">
      <div>
        <span class="detail-label">${App.escapeHtml(language)}</span>
        <h2>${App.escapeHtml(translation)}</h2>
        <p>Traducción registrada para <strong>${App.escapeHtml(word.espanol)}</strong></p>
      </div>
      <div class="word-detail-actions">
        ${pdfAction}
        <button class="icon-btn ${word.favorito ? 'active' : ''}" type="button" data-fav="${App.escapeHtml(word.id)}" aria-label="Guardar ${App.escapeHtml(word.espanol)} en favoritos" title="Favorito">♡</button>
      </div>
    </header>
    ${pronunciation}
    <section class="ficha-territorial" data-ficha-id="${App.escapeHtml(word.id)}" aria-live="polite"></section>
    <div class="word-detail-columns">
      <div class="word-detail-main">
        <section class="meaning-panel">
          <span class="detail-label">Significado y definición</span>
          <p>${App.escapeHtml(word.significado || 'No hay una definición registrada.')}</p>
          <span class="detail-label">Ejemplo de uso</span>
          <ul class="example-list">${examples}</ul>
        </section>
        <div class="provenance-grid">
          <article class="provenance-card"><span class="provenance-icon" aria-hidden="true">◉</span><div><span class="detail-label">Pueblo o comunidad</span>${community}<p class="muted">Descripción cultural no disponible en los registros actuales.</p></div></article>
          <article class="provenance-card"><span class="provenance-icon" aria-hidden="true">⌖</span><div><span class="detail-label">Región</span>${region}<p class="muted">Información territorial adicional no disponible.</p></div></article>
        </div>
      </div>
      <aside class="word-detail-aside">
        <div class="verified-image-placeholder"><span aria-hidden="true">◇</span><strong>Imagen no disponible</strong><small>No hay una imagen cultural verificada para este registro.</small></div>
        <div class="language-fact"><span class="detail-label">Lengua</span><strong>${App.escapeHtml(language)}</strong><span>${App.escapeHtml(word.lengua?.familiaLinguistica || 'Familia lingüística no registrada')}</span></div>
        <div class="language-fact"><span class="detail-label">Categoría</span><strong>${App.escapeHtml(word.categoria || 'Sin categoría')}</strong>${categoryAction}</div>
        <section class="language-fact referencia-externa" data-referencia-id="${App.escapeHtml(word.id)}" aria-live="polite"><span class="detail-label">Referencia externa</span><p class="muted">Consultando Wikipedia…</p></section>
      </aside>
    </div>
  </article>`;
}

function pronunciationAudio(word) {
  return word.audios?.find(audio =>
    typeof audio?.urlAudio === 'string'
    && /^\/uploads\/audio\/[0-9a-f-]{36}\.(?:mp3|wav|ogg|m4a)$/i.test(audio.urlAudio.trim())
    && /pronunci/i.test(audio.tipo || '')
  ) || null;
}

function pronunciationControls(audio) {
  const url = App.escapeHtml(audio.urlAudio);
  return `<div class="pronunciation-control" data-audio-container>
    <button class="btn btn-outline btn-sm audio-toggle" type="button" data-audio-play aria-pressed="false">▶ Escuchar pronunciación</button>
    <audio class="audio-player" controls preload="none" src="${url}">Tu navegador no puede reproducir este audio.</audio>
  </div>`;
}

function wordCard(word) {
  return `<article class="card word-card" data-word-id="${App.escapeHtml(word.id)}">
    <div class="word-top"><span class="tag">${App.escapeHtml(word.categoria)}</span><button class="icon-btn ${word.favorito ? 'active' : ''}" type="button" data-fav="${App.escapeHtml(word.id)}" aria-label="Guardar ${App.escapeHtml(word.espanol)} en favoritos" title="Favorito">♡</button></div>
    <h3>${App.escapeHtml(word.espanol)}</h3>
    <div class="translation">${App.escapeHtml(App.firstTranslation(word))}</div>
    <p class="word-language">${App.escapeHtml(word.traducciones?.[0]?.lengua || word.lengua?.nombre || 'Lengua no especificada')}</p>
    <p>${App.escapeHtml(word.significado)}</p>
    <button class="btn btn-outline btn-sm" type="button" data-open="${App.escapeHtml(word.id)}">Ver ficha</button>
  </article>`;
}

function bindWordActions(root, words) {
  root.querySelectorAll('[data-open]').forEach(button => {
    button.addEventListener('click', async () => {
      try {
        const word = words.find(item => String(item.id) === button.dataset.open)
          || await App.request(`/api/diccionario/palabras/${encodeURIComponent(button.dataset.open)}`);
        const detail = document.getElementById('resultDetail');
        detail.innerHTML = detailCard(word);
        detail.classList.remove('hidden');
        bindWordActions(detail, [word]);
        enrichFicha(detail);
        detail.scrollIntoView({behavior: 'smooth', block: 'start'});
      } catch (error) {
        App.toast(`No se pudo abrir la ficha: ${error.message}`);
      }
    });
  });
  root.querySelectorAll('[data-browse-category]').forEach(button => {
    button.addEventListener('click', () => {
      showView('categories', true);
      loadCategory(button.dataset.browseCategory);
    });
  });
  bindFavoriteActions(root, words);
}

function bindCategoryActions(root, words) {
  root.querySelectorAll('[data-category-select]').forEach(button => {
    button.addEventListener('click', () => {
      const word = words.find(item => String(item.id) === button.dataset.categorySelect);
      if (word) selectCategoryWord(word);
    });
  });
  root.querySelectorAll('[data-download-pdf]').forEach(button => {
    button.addEventListener('click', async () => {
      const word = words.find(item => String(item.id) === button.dataset.downloadPdf);
      if (!word) {
        App.toast('No se pudo identificar la palabra seleccionada.');
        return;
      }

      button.disabled = true;
      const originalLabel = button.textContent;
      button.textContent = 'Generando ficha…';
      try {
        const pdf = await App.requestPdf(
          `/api/usuario/palabras/${encodeURIComponent(word.id)}/pdf`
        );
        const primaryTranslation = word.traducciones?.find(item =>
          item.lengua === word.lengua?.nombre
        )?.traduccion || word.espanol;
        const slug = primaryTranslation.normalize('NFD')
          .replace(/[\u0300-\u036f]/g, '')
          .toLowerCase()
          .replace(/[^a-z0-9]+/g, '-')
          .replace(/^-|-$/g, '') || `palabra-${word.id}`;
        const link = document.createElement('a');
        const objectUrl = URL.createObjectURL(pdf);
        link.href = objectUrl;
        link.download = `ficha-${slug}.pdf`;
        link.hidden = true;
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000);
      } catch (error) {
        App.toast(`No se pudo descargar la ficha PDF: ${error.message}`);
      } finally {
        button.disabled = false;
        button.textContent = originalLabel;
      }
    });
  });
  bindFavoriteActions(root, words);
  bindAudioControls(root);
}

function bindFavoriteActions(root, words) {
  root.querySelectorAll('[data-fav]').forEach(button => {
    button.addEventListener('click', () => toggleFavorite(button.dataset.fav, words));
  });
}

function bindAudioControls(root) {
  root.querySelectorAll('[data-audio-play]').forEach(button => {
    const audio = button.closest('[data-audio-container]')?.querySelector('audio');
    if (!audio) return;

    const updateButton = () => {
      const playing = !audio.paused && !audio.ended;
      button.textContent = playing ? 'Ⅱ Pausar pronunciación' : '▶ Escuchar pronunciación';
      button.setAttribute('aria-pressed', String(playing));
    };

    button.addEventListener('click', async () => {
      try {
        if (audio.paused) await audio.play();
        else audio.pause();
      } catch {
        App.toast('No se pudo reproducir el audio de pronunciación.');
      }
    });
    audio.addEventListener('play', () => {
      document.querySelectorAll('.audio-player').forEach(otherAudio => {
        if (otherAudio !== audio) otherAudio.pause();
      });
      updateButton();
    });
    audio.addEventListener('pause', updateButton);
    audio.addEventListener('ended', updateButton);
    audio.addEventListener('error', () => App.toast('No se pudo cargar el audio de pronunciación.'), {once: true});
  });
}

async function toggleFavorite(id, words) {
  if (!currentUser) {
    const next = encodeURIComponent(`${location.pathname}${location.search}${location.hash}`);
    location.href = `/login.html?next=${next}`;
    return;
  }

  const word = words.find(item => String(item.id) === String(id));
  const isFavorite = Boolean(word?.favorito);
  try {
    await App.request(`/api/usuario/favoritos/${encodeURIComponent(id)}`, {method: isFavorite ? 'DELETE' : 'POST'});
    if (word) word.favorito = !isFavorite;
    document.querySelectorAll('[data-fav]').forEach(button => {
      if (button.dataset.fav === String(id)) button.classList.toggle('active', !isFavorite);
    });
    App.toast(isFavorite ? 'Eliminado de favoritos.' : 'Guardado en favoritos.');
  } catch (error) {
    App.toast(`No se pudo actualizar el favorito: ${error.message}`);
  }
}

async function renderCatalogImageAdmin(tipo, containerId) {
  const container = document.getElementById(containerId);
  if (!container) return;
  const allowed = ['EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO'].includes(currentUser?.rol);
  if (!allowed) {
    container.classList.add('hidden');
    return;
  }
  container.classList.remove('hidden');
  container.innerHTML = '<div class="empty">Cargando panel de fotografias...</div>';
  try {
    const items = await App.request(`/api/admin/catalogo/imagenes/${tipo}`);
    container.innerHTML = `
      <div class="section-heading">
        <div><span class="eyebrow">Panel editorial</span><h2>Fotografias de ${tipo === 'PUEBLO' ? 'pueblos y comunidades' : 'regiones'}</h2>
        <p>Los registros sin imagen se conservan y no aparecen en el catalogo publico hasta tener fotografia.</p></div>
      </div>
      <div class="catalog-upload-grid">
        ${items.map(item => `
          <form class="catalog-upload-card" data-image-upload data-tipo="${tipo}" data-id="${item.entidadId}">
            <h3>${App.escapeHtml(item.nombre)}</h3>
            ${item.imagenUrl ? `<img class="entity-photo" src="${App.escapeHtml(item.imagenUrl)}" alt="Fotografia actual de ${App.escapeHtml(item.nombre)}">` : '<p class="muted">Aun no tiene fotografia publicada.</p>'}
            <label>Fotografia (JPG, PNG, WEBP o GIF, maximo 12 MB)
              <input type="file" name="imagen" accept="image/jpeg,image/png,image/webp,image/gif" required>
            </label>
            <label>Descripcion cultural o geografica
              <textarea name="descripcion" rows="2" maxlength="3000" placeholder="Escribe solo informacion documentada"></textarea>
            </label>
            <label>Fuente de la fotografia o descripcion
              <input name="fuenteNombre" maxlength="250" placeholder="Institucion, archivo o autor">
            </label>
            <label>URL de la fuente
              <input name="fuenteUrl" type="url" maxlength="1000" placeholder="https://...">
            </label>
            <button class="btn btn-primary btn-sm" type="submit">${item.imagenUrl ? 'Reemplazar fotografia' : 'Publicar fotografia'}</button>
          </form>
        `).join('')}
      </div>`;
    container.querySelectorAll('[data-image-upload]').forEach(form => {
      form.addEventListener('submit', async event => {
        event.preventDefault();
        const file = form.querySelector('input[name="imagen"]').files[0];
        if (!file) { App.toast('Selecciona una fotografia.'); return; }
        const data = new FormData();
        data.append('imagen', file);
        data.append('descripcion', form.querySelector('[name="descripcion"]').value);
        data.append('fuenteNombre', form.querySelector('[name="fuenteNombre"]').value);
        data.append('fuenteUrl', form.querySelector('[name="fuenteUrl"]').value);
        const button = form.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
          await App.request(`/api/admin/catalogo/imagenes/${tipo}/${form.dataset.id}`, {method: 'POST', body: data});
          App.toast('Fotografia publicada correctamente.');
          await loadDirectoryOptions();
          if (tipo === 'PUEBLO') await loadPeople();
          else await loadRegions();
        } catch (error) {
          App.toast(`No se pudo publicar la fotografia: ${error.message}`);
        } finally {
          button.disabled = false;
        }
      });
    });
  } catch (error) {
    container.innerHTML = `<div class="empty">No se pudo cargar el panel editorial: ${App.escapeHtml(error.message)}</div>`;
  }
}

// Catalogo completo de pueblos y comunidades (no solo los que tienen fotografia).
let peopleCatalog = null;
async function catalogPeople() {
  if (!peopleCatalog) peopleCatalog = await App.request('/api/diccionario/pueblos-comunidades/catalogo');
  return peopleCatalog;
}

async function loadPeople() {
  const container = document.getElementById('peopleList');
  if (communities === null) await loadDirectoryOptions();
  await renderCatalogImageAdmin('PUEBLO', 'peopleAdminUpload');
  container.innerHTML = '<div class="empty">Cargando pueblos y comunidades...</div>';
  try {
    const catalog = await catalogPeople();
    if (!catalog.length) {
      container.innerHTML = '<div class="empty">Aún no hay pueblos o comunidades registrados en el catálogo.</div>';
      return;
    }
    container.innerHTML = catalog.map(item => {
      const image = communityImages.find(entry => entry.nombre === item.nombre);
      const description = image?.descripcion || item.descripcionCultural;
      return `<article class="entity-card${image ? '' : ' territory-card'}">
        ${image ? `<img class="entity-photo" src="${App.escapeHtml(image.imagenUrl)}" alt="Fotografia de ${App.escapeHtml(item.nombre)}" loading="lazy">` : ''}
        <div class="entity-card-copy"><span class="detail-label">${App.escapeHtml(item.tipoDescripcion || puebloTipoLabels[item.tipo] || 'Pueblo o comunidad')}</span><h2>${App.escapeHtml(item.nombre)}</h2>
        <p>${description ? App.escapeHtml(description) : '<span class="muted">Descripción cultural aún no documentada.</span>'}</p>
        <button class="btn btn-outline btn-sm" type="button" data-open-community="${App.escapeHtml(item.nombre)}">Explorar ficha</button></div>
      </article>`;
    }).join('');
    container.querySelectorAll('[data-open-community]').forEach(button => {
      button.addEventListener('click', () => openCommunity(button.dataset.openCommunity));
    });
  } catch (error) {
    container.innerHTML = '<div class="empty">No se pudieron cargar los pueblos y comunidades.</div>';
    App.toast(`No se pudieron cargar los pueblos y comunidades: ${error.message}`);
  }
}

async function openCommunity(community) {
  const detail = document.getElementById('peopleDetail');
  const image = communityImages.find(item => item.nombre === community);
  const info = peopleCatalog?.find(item => item.nombre === community);
  const description = image?.descripcion || info?.descripcionCultural;
  const source = image?.fuenteNombre ? image : (info?.fuenteNombre || info?.fuenteUrl ? info : null);
  detail.classList.remove('hidden');
  detail.innerHTML = '<div class="empty">Cargando informacion registrada...</div>';
  try {
    const words = await fetchFilteredWords({puebloComunidad: community});
    const associatedRegions = uniqueValues(words.map(word => word.region));
    const associatedLanguages = uniqueValues(words.map(word => word.traducciones?.[0]?.lengua || word.lengua?.nombre));
    detail.innerHTML = `<div class="entity-detail-heading">
      <div><span class="eyebrow">Ficha territorial</span><h2>${App.escapeHtml(community)}</h2><p>${words.length} palabra(s) asociada(s) en los registros disponibles.</p></div>
      ${image ? `<img class="entity-photo entity-photo-detail" src="${App.escapeHtml(image.imagenUrl)}" alt="Fotografia de ${App.escapeHtml(community)}">` : ''}
    </div>
    <div class="entity-facts">
      <article><span class="detail-label">Descripcion cultural</span><p>${App.escapeHtml(description || 'No hay una descripcion cultural documentada para este registro.')}</p></article>
      <article><span class="detail-label">Regiones asociadas</span><p>${associatedRegions.length ? associatedRegions.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin region asociada explicitamente.</span>'}</p></article>
      <article><span class="detail-label">Lenguas en sus registros</span><p>${associatedLanguages.length ? associatedLanguages.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin lenguas registradas.</span>'}</p></article>
      ${source ? `<article><span class="detail-label">Fuente</span><p>${sourceLink(source.fuenteNombre, source.fuenteUrl)}</p></article>` : ''}
    </div>
    <div class="section-heading compact-heading"><div><h3>Palabras registradas</h3><p>Solo se muestran asociaciones presentes en los datos.</p></div></div>
    <div id="peopleRelatedWords" class="grid grid-3"></div>
    <div id="peopleWordDetail" class="directory-word-detail hidden"></div>`;
    renderDirectoryWords('peopleRelatedWords', 'peopleWordDetail', words);
    detail.scrollIntoView({behavior: 'smooth', block: 'start'});
  } catch (error) {
    detail.innerHTML = '<div class="empty">No se pudo cargar la ficha del pueblo o comunidad.</div>';
    App.toast(`No se pudo cargar la ficha: ${error.message}`);
  }
}

async function loadRegions() {
  const container = document.getElementById('regionList');
  if (regions === null) await loadDirectoryOptions();
  await renderCatalogImageAdmin('REGION', 'regionAdminUpload');
  container.innerHTML = '<div class="empty">Cargando regiones...</div>';
  try {
    const naturalRegions = await cachedRequest('/api/diccionario/regiones-naturales');
    if (!naturalRegions.length) {
      container.innerHTML = '<div class="empty">Aún no hay regiones naturales registradas en el catálogo.</div>';
      return;
    }
    const merged = naturalRegions.map(region => {
      const image = (regions || []).find(item => String(item.entidadId) === String(region.id));
      return {...region, imagenUrl: image?.imagenUrl, descripcion: image?.descripcion, fuenteNombre: image?.fuenteNombre, fuenteUrl: image?.fuenteUrl};
    });
    container.innerHTML = merged.map(region => {
      const regionLanguages = languages.filter(language => language.region === region.nombre);
      return `<article class="entity-card${region.imagenUrl ? '' : ' territory-card'}">
        ${region.imagenUrl ? `<img class="entity-photo" src="${App.escapeHtml(region.imagenUrl)}" alt="Fotografia de la region ${App.escapeHtml(region.nombre)}" loading="lazy">` : ''}
        <div class="entity-card-copy"><span class="detail-label">Region natural</span><h2>${App.escapeHtml(region.nombre)}</h2>
        ${region.descripcion ? `<p>${App.escapeHtml(region.descripcion)}</p>` : ''}
        <p>${App.escapeHtml(region.totalDepartamentos ?? 0)} departamento(s) en el catálogo · ${regionLanguages.length} lengua(s) registradas.</p>
        <button class="btn btn-outline btn-sm" type="button" data-open-region="${App.escapeHtml(region.id)}">Explorar region</button></div>
      </article>`;
    }).join('');
    container.querySelectorAll('[data-open-region]').forEach(button => {
      button.addEventListener('click', () => {
        const region = merged.find(item => String(item.id) === button.dataset.openRegion);
        if (region) openRegion(region);
      });
    });
  } catch (error) {
    container.innerHTML = '<div class="empty">No se pudieron cargar las regiones.</div>';
    App.toast(`No se pudieron cargar las regiones: ${error.message}`);
  }
}

async function openRegion(region) {
  const detail = document.getElementById('regionDetail');
  detail.classList.remove('hidden');
  detail.innerHTML = '<div class="empty">Cargando informacion registrada...</div>';
  try {
    const words = await fetchFilteredWords({regionId: region.id});
    const associatedPeoples = uniqueValues(words.map(word => word.puebloComunidad));
    const regionLanguages = languages.filter(language => language.region === region.nombre).map(language => language.nombre);
    detail.innerHTML = `<div class="entity-detail-heading">
      <div><span class="eyebrow">Ficha regional</span><h2>${App.escapeHtml(region.nombre)}</h2><p>${words.length} palabra(s) asociada(s) explicitamente a esta region.</p></div>
      ${region.imagenUrl ? `<img class="entity-photo entity-photo-detail" src="${App.escapeHtml(region.imagenUrl)}" alt="Fotografia de ${App.escapeHtml(region.nombre)}">` : ''}
    </div>
    <div class="entity-facts">
      <article><span class="detail-label">Descripcion geografica</span><p>${App.escapeHtml(region.descripcion || 'No hay una descripcion geografica documentada para este registro.')}</p></article>
      <article><span class="detail-label">Pueblos y comunidades</span><p>${associatedPeoples.length ? associatedPeoples.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin asociaciones explicitas en las palabras.</span>'}</p></article>
      <article><span class="detail-label">Lenguas relacionadas</span><p>${regionLanguages.length ? regionLanguages.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin lenguas asociadas en los registros.</span>'}</p></article>
      ${region.fuenteNombre ? `<article><span class="detail-label">Fuente</span><p>${App.escapeHtml(region.fuenteNombre)} ${region.fuenteUrl ? `· <a href="${App.escapeHtml(region.fuenteUrl)}" target="_blank" rel="noopener noreferrer">Consultar fuente</a>` : ''}</p></article>` : ''}
    </div>
    <div class="section-heading compact-heading"><div><h3>Palabras registradas</h3><p>La relacion corresponde al campo de region de cada palabra.</p></div></div>
    <div id="regionRelatedWords" class="grid grid-3"></div>
    <div id="regionWordDetail" class="directory-word-detail hidden"></div>`;
    renderDirectoryWords('regionRelatedWords', 'regionWordDetail', words);
    detail.scrollIntoView({behavior: 'smooth', block: 'start'});
  } catch (error) {
    detail.innerHTML = '<div class="empty">No se pudo cargar la ficha de la region.</div>';
    App.toast(`No se pudo cargar la ficha: ${error.message}`);
  }
}

// =====================================================================
// PALABRAS: listado propio de las palabras publicadas, con filtros.
// =====================================================================
let wordsViewWords = [];
let wordsFilterBound = false;

function fillWordsFilterOptions() {
  const languageSelect = document.getElementById('wordsLanguage');
  const categorySelect = document.getElementById('wordsCategory');
  if (languageSelect.options.length <= 1 && languages.length) {
    languageSelect.innerHTML = '<option value="">Todas las lenguas</option>' + languages.map(language =>
      `<option value="${App.escapeHtml(language.id)}">${App.escapeHtml(language.nombre)}</option>`).join('');
  }
  if (categorySelect.options.length <= 1 && categories.length) {
    categorySelect.innerHTML = '<option value="">Todas las categorías</option>' + categories.map(category =>
      `<option value="${App.escapeHtml(category)}">${App.escapeHtml(category)}</option>`).join('');
  }
}

function loadWordsView() {
  fillWordsFilterOptions();
  if (!wordsFilterBound) {
    wordsFilterBound = true;
    const form = document.getElementById('wordsFilter');
    form.addEventListener('submit', event => {
      event.preventDefault();
      filterWords();
    });
    // El evento reset ocurre antes de limpiar los campos: se consulta despues.
    form.addEventListener('reset', () => setTimeout(filterWords));
    document.getElementById('wordsLanguage').addEventListener('change', filterWords);
    document.getElementById('wordsCategory').addEventListener('change', filterWords);
  }
  filterWords();
}

async function filterWords() {
  const q = document.getElementById('wordsQuery').value.trim();
  const lenguaId = document.getElementById('wordsLanguage').value;
  const categoria = document.getElementById('wordsCategory').value;
  const list = document.getElementById('wordsList');
  const count = document.getElementById('wordsCount');
  const detail = document.getElementById('wordsDetail');
  list.innerHTML = '<div class="empty">Cargando palabras…</div>';
  try {
    wordsViewWords = q || lenguaId || categoria
      ? await fetchFilteredWords({q, lenguaId, categoria})
      : await App.request('/api/diccionario/palabras');
    count.textContent = wordsViewWords.length
      ? `${wordsViewWords.length} palabra(s) publicada(s)${q || lenguaId || categoria ? ' con los filtros aplicados' : ''}.`
      : '';
    list.innerHTML = wordsViewWords.length
      ? wordsViewWords.map(wordsRow).join('')
      : '<div class="empty">No hay palabras publicadas con esos filtros.</div>';
    list.querySelectorAll('[data-words-select]').forEach(button => {
      button.addEventListener('click', () => {
        const word = wordsViewWords.find(item => String(item.id) === button.dataset.wordsSelect);
        if (word) selectWordsWord(word);
      });
    });
    bindFavoriteActions(list, wordsViewWords);
    bindAudioControls(list);
    if (wordsViewWords.length) selectWordsWord(wordsViewWords[0]);
    else detail.innerHTML = '<div class="empty detail-empty">Selecciona una palabra para consultar su ficha.</div>';
  } catch (error) {
    count.textContent = '';
    list.innerHTML = '<div class="empty">No se pudieron cargar las palabras.</div>';
    App.toast(`No se pudieron cargar las palabras: ${error.message}`);
  }
}

function wordsRow(word) {
  const translation = App.firstTranslation(word);
  const language = word.traducciones?.[0]?.lengua || word.lengua?.nombre || 'Lengua no especificada';
  const audio = pronunciationAudio(word);
  return `<article class="category-word-row" data-word-id="${App.escapeHtml(word.id)}">
    <div class="category-word-heading">
      <button class="category-word-select" type="button" data-words-select="${App.escapeHtml(word.id)}" aria-pressed="false">
        <span class="category-word-spanish">${App.escapeHtml(word.espanol)}</span>
        <span class="category-word-translation">${App.escapeHtml(translation)}</span>
        <span class="category-word-language">${App.escapeHtml(language)} · ${App.escapeHtml(word.categoria || 'Sin categoría')}</span>
        <span class="words-row-meaning">${App.escapeHtml(word.significado || '')}</span>
      </button>
      <button class="icon-btn ${word.favorito ? 'active' : ''}" type="button" data-fav="${App.escapeHtml(word.id)}" aria-label="Guardar ${App.escapeHtml(word.espanol)} en favoritos" title="Favorito">♡</button>
    </div>
    ${audio ? pronunciationControls(audio) : ''}
  </article>`;
}

function selectWordsWord(word) {
  document.querySelectorAll('[data-words-select]').forEach(button => {
    const selected = button.dataset.wordsSelect === String(word.id);
    button.setAttribute('aria-pressed', String(selected));
    button.closest('.category-word-row')?.classList.toggle('is-selected', selected);
  });
  const detail = document.getElementById('wordsDetail');
  detail.innerHTML = detailCard(word, true);
  bindCategoryActions(detail, [word]);
  enrichFicha(detail);
}

// =====================================================================
// PUEBLOS Y TERRITORIOS: catalogo de pueblos con su relacion territorial.
// =====================================================================
let peoplesTerritoriesData = null;
const normalizeText = value => String(value || '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();

function renderTerritorialProposalLink() {
  const box = document.getElementById('ptProposal');
  const links = {
    EDITOR: ['/panel.html#propuestas/territorio', 'Proponer un cambio territorial', '¿Encontraste un dato que falta o debe corregirse? Envía una propuesta con su fuente; un administrador la revisará.'],
    ADMINISTRADOR: ['/panel.html#catalogos/relaciones', 'Administrar catálogos territoriales', 'Puedes corregir pueblos, departamentos y relaciones desde los catálogos del panel.'],
    SUPER_USUARIO: ['/panel.html#catalogos/relaciones', 'Administrar catálogos territoriales', 'Puedes corregir pueblos, departamentos y relaciones desde los catálogos del panel.']
  }[currentUser?.rol];
  box.classList.toggle('hidden', !links);
  if (links) box.innerHTML = `<p>${App.escapeHtml(links[2])}</p><a class="btn btn-secondary btn-sm" href="${links[0]}">${App.escapeHtml(links[1])}</a>`;
}

async function loadPeoplesTerritories() {
  const list = document.getElementById('ptList');
  renderTerritorialProposalLink();
  if (!peoplesTerritoriesData) {
    list.innerHTML = '<div class="empty">Cargando pueblos y territorios…</div>';
    try {
      const [peoples, relations, departments, naturalRegions] = await Promise.all([
        catalogPeople(),
        cachedRequest('/api/diccionario/relaciones-territoriales'),
        cachedRequest('/api/diccionario/departamentos/catalogo'),
        cachedRequest('/api/diccionario/regiones-naturales')
      ]);
      const departmentById = new Map(departments.map(department => [department.id, department]));
      peoplesTerritoriesData = peoples.map(people => {
        const own = relations.filter(relation => relation.puebloComunidadId === people.id);
        return {
          ...people,
          relaciones: own,
          departamentos: uniqueValues(own.map(relation => relation.departamento)),
          regiones: uniqueValues(own.flatMap(relation => departmentById.get(relation.departamentoId)?.regiones || [])),
          lenguas: uniqueValues(own.map(relation => relation.lengua))
        };
      }).sort((a, b) => (b.relaciones.length > 0) - (a.relaciones.length > 0) || a.nombre.localeCompare(b.nombre, 'es'));
      peoplesTerritoriesData.departmentById = departmentById;

      document.getElementById('ptRegion').innerHTML = '<option value="">Todas las regiones</option>' + naturalRegions.map(region =>
        `<option value="${App.escapeHtml(region.nombre)}">${App.escapeHtml(region.nombre)}</option>`).join('');
      const types = [...new Map(peoples.map(people => [people.tipo, people.tipoDescripcion || puebloTipoLabels[people.tipo] || 'Sin clasificar'])).entries()];
      document.getElementById('ptTipo').innerHTML = '<option value="">Todos los tipos</option>' + types.map(([value, label]) =>
        `<option value="${App.escapeHtml(value || '')}">${App.escapeHtml(label)}</option>`).join('');
      const form = document.getElementById('ptFilter');
      form.addEventListener('submit', event => event.preventDefault());
      form.addEventListener('input', renderPeoplesTerritories);
      form.addEventListener('change', renderPeoplesTerritories);
      form.addEventListener('reset', () => setTimeout(renderPeoplesTerritories));
    } catch (error) {
      list.innerHTML = '<div class="empty">No se pudieron cargar los pueblos y territorios.</div>';
      App.toast(`No se pudieron cargar los pueblos y territorios: ${error.message}`);
      return;
    }
  }
  renderPeoplesTerritories();
}

function renderPeoplesTerritories() {
  const query = normalizeText(document.getElementById('ptQuery').value.trim());
  const region = document.getElementById('ptRegion').value;
  const type = document.getElementById('ptTipo').value;
  const matches = peoplesTerritoriesData.filter(people =>
    (!type || people.tipo === type)
    && (!region || people.regiones.includes(region))
    && (!query || [people.nombre, ...people.departamentos, ...people.lenguas].some(value => normalizeText(value).includes(query))));
  const documented = matches.filter(people => people.relaciones.length).length;
  document.getElementById('ptCount').textContent = matches.length
    ? `${matches.length} pueblo(s) o comunidad(es) · ${documented} con relación territorial documentada.`
    : '';
  const list = document.getElementById('ptList');
  list.innerHTML = matches.length ? matches.map(people => `
    <article class="entity-card territory-card">
      <div class="entity-card-copy">
        <span class="detail-label">${App.escapeHtml(people.tipoDescripcion || puebloTipoLabels[people.tipo] || 'Sin clasificar')}</span>
        <h2>${App.escapeHtml(people.nombre)}</h2>
        ${people.relaciones.length ? `
          <p><strong>Departamento(s):</strong> ${people.departamentos.map(App.escapeHtml).join(' · ')}</p>
          <p><strong>Región(es):</strong> ${people.regiones.length ? people.regiones.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin región registrada.</span>'}</p>
          <p><strong>Lengua(s):</strong> ${people.lenguas.map(App.escapeHtml).join(' · ')}</p>`
          : '<p class="muted">Sin relación territorial documentada todavía.</p>'}
        <button class="btn btn-outline btn-sm" type="button" data-pt-open="${App.escapeHtml(people.id)}">Ver información</button>
      </div>
    </article>`).join('') : '<div class="empty">No hay pueblos o comunidades con esos filtros.</div>';
  list.querySelectorAll('[data-pt-open]').forEach(button => {
    button.addEventListener('click', () => openPeopleTerritory(button.dataset.ptOpen));
  });
}

async function openPeopleTerritory(id) {
  const people = peoplesTerritoriesData.find(item => String(item.id) === String(id));
  if (!people) return;
  const detail = document.getElementById('ptDetail');
  detail.classList.remove('hidden');
  detail.innerHTML = '<div class="empty">Cargando información registrada…</div>';
  const regionsOf = relation => peoplesTerritoriesData.departmentById.get(relation.departamentoId)?.regiones || [];
  detail.innerHTML = `<div class="entity-detail-heading">
      <div><span class="eyebrow">${App.escapeHtml(people.tipoDescripcion || puebloTipoLabels[people.tipo] || 'Sin clasificar')}</span><h2>${App.escapeHtml(people.nombre)}</h2>
      <p>${people.relaciones.length} relación(es) territorial(es) documentada(s).</p></div>
    </div>
    <div class="entity-facts">
      <article><span class="detail-label">Descripción cultural</span><p>${App.escapeHtml(people.descripcionCultural || 'No hay una descripción cultural documentada para este registro.')}</p></article>
      <article><span class="detail-label">Fuente del registro</span><p>${sourceLink(people.fuenteNombre, people.fuenteUrl)}</p></article>
      ${people.observaciones ? `<article><span class="detail-label">Observaciones</span><p>${App.escapeHtml(people.observaciones)}</p></article>` : ''}
    </div>
    <div class="section-heading compact-heading"><div><h3>Relación territorial</h3><p>Departamento, región natural y lengua según las fuentes registradas.</p></div></div>
    ${people.relaciones.length ? `<ul class="pt-relations">${people.relaciones.map(relation => `
      <li><strong>${App.escapeHtml(relation.departamento)}</strong>${regionsOf(relation).length ? ` <small class="muted">(${regionsOf(relation).map(App.escapeHtml).join(' · ')})</small>` : ''}
        · Lengua: ${App.escapeHtml(relation.lengua)}
        <small>Fuente: ${sourceLink(relation.fuenteNombre, relation.fuenteUrl)}</small>
        ${relation.observaciones ? `<small>${App.escapeHtml(relation.observaciones)}</small>` : ''}</li>`).join('')}</ul>`
      : '<div class="empty">Todavía no hay una relación territorial documentada para este pueblo o comunidad.</div>'}
    <div class="section-heading compact-heading"><div><h3>Palabras registradas</h3><p>Palabras publicadas asociadas a este pueblo o comunidad.</p></div></div>
    <div id="ptWords" class="grid grid-3"><div class="empty">Cargando palabras…</div></div>
    <div id="ptWordDetail" class="directory-word-detail hidden"></div>`;
  detail.scrollIntoView({behavior: 'smooth', block: 'start'});
  try {
    const words = await fetchFilteredWords({puebloComunidad: people.nombre});
    renderDirectoryWords('ptWords', 'ptWordDetail', words);
  } catch (error) {
    document.getElementById('ptWords').innerHTML = '<div class="empty">No se pudieron cargar las palabras asociadas.</div>';
  }
}

function uniqueValues(values) {
  return [...new Set(values.filter(value => typeof value === 'string' && value.trim()))];
}

function directoryWordCard(word) {
  return `<article class="card word-card directory-word-card">
    <span class="tag">${App.escapeHtml(word.categoria)}</span>
    <h3>${App.escapeHtml(word.espanol)}</h3>
    <div class="translation">${App.escapeHtml(App.firstTranslation(word))}</div>
    <p>${App.escapeHtml(word.significado)}</p>
    <button class="btn btn-outline btn-sm" type="button" data-directory-word="${App.escapeHtml(word.id)}">Ver ficha</button>
  </article>`;
}

function renderDirectoryWords(listId, detailId, words) {
  const container = document.getElementById(listId);
  container.innerHTML = words.length
    ? words.map(directoryWordCard).join('')
    : '<div class="empty">No hay palabras asociadas en los registros disponibles.</div>';
  container.querySelectorAll('[data-directory-word]').forEach(button => {
    button.addEventListener('click', () => {
      const word = words.find(item => String(item.id) === button.dataset.directoryWord);
      if (!word) return;
      const detail = document.getElementById(detailId);
      detail.innerHTML = detailCard(word);
      detail.classList.remove('hidden');
      bindWordActions(detail, [word]);
      enrichFicha(detail);
      detail.scrollIntoView({behavior: 'smooth', block: 'start'});
    });
  });
}

async function loadFavorites() {
  const container = document.getElementById('favoritesList');
  if (!currentUser) {
    container.innerHTML = loginRequiredMessage('Inicia sesión para consultar tus favoritos.');
    return;
  }
  container.innerHTML = '<div class="empty">Cargando favoritos…</div>';
  try {
    const favorites = await App.request('/api/usuario/favoritos');
    if (favorites.some(favorite => !favorite?.palabra)) {
      throw new Error('El servidor devolvió un favorito sin su palabra asociada.');
    }
    container.innerHTML = favorites.length
      ? favorites.map(favorite => favoriteCard(favorite.palabra)).join('')
      : '<div class="empty">Todavía no has guardado favoritos.</div>';
    container.querySelectorAll('[data-remove-favorite]').forEach(button => {
      button.addEventListener('click', () => removeFavorite(button.dataset.removeFavorite));
    });
  } catch (error) {
    container.innerHTML = '<div class="empty">No se pudieron cargar tus favoritos.</div>';
    App.toast(`No se pudieron cargar tus favoritos: ${error.message}`);
  }
}

function favoriteCard(word) {
  return `<article class="card word-card">
    <div class="word-top"><span class="tag">${App.escapeHtml(word.categoria)}</span><button class="icon-btn active" type="button" data-remove-favorite="${App.escapeHtml(word.id)}" aria-label="Quitar ${App.escapeHtml(word.espanol)} de favoritos" title="Quitar de favoritos">♡</button></div>
    <h3>${App.escapeHtml(word.espanol)}</h3>
    <div class="translation">${App.escapeHtml(App.firstTranslation(word))}</div>
    <p class="word-language">${App.escapeHtml(word.traducciones?.[0]?.lengua || word.lengua?.nombre || 'Lengua no especificada')}</p>
    <p>${App.escapeHtml(word.significado)}</p>
    <button class="btn btn-outline btn-sm" type="button" data-favorite-search="${App.escapeHtml(word.espanol)}">Buscar palabra</button>
  </article>`;
}

async function removeFavorite(id) {
  try {
    await App.request(`/api/usuario/favoritos/${encodeURIComponent(id)}`, {method: 'DELETE'});
    App.toast('Favorito eliminado.');
    await loadFavorites();
  } catch (error) {
    App.toast(`No se pudo eliminar el favorito: ${error.message}`);
  }
}

function bindHistoryActions() {
  document.getElementById('clearHistory').addEventListener('click', clearHistory);
  document.getElementById('favoritesList').addEventListener('click', event => {
    const button = event.target.closest('[data-favorite-search]');
    if (!button) return;
    resetSearchFields();
    searchInput().value = button.dataset.favoriteSearch;
    search();
  });
}

async function loadHistory() {
  const container = document.getElementById('historyList');
  const clearButton = document.getElementById('clearHistory');
  if (!currentUser) {
    clearButton.classList.add('hidden');
    container.innerHTML = loginRequiredMessage('Inicia sesión para consultar tu historial.');
    return;
  }
  clearButton.classList.remove('hidden');
  container.innerHTML = '<div class="empty">Cargando historial…</div>';
  try {
    const historyRows = await App.request('/api/usuario/historial');
    container.innerHTML = historyRows.length
      ? historyRows.map(row => `<article class="list-item">
          <div><h3>${App.escapeHtml(row.palabra)}${row.traduccion ? ` <span>→ ${App.escapeHtml(row.traduccion)}</span>` : ''}</h3><p>${row.fecha ? new Date(row.fecha).toLocaleString('es-CO') : 'Fecha no disponible'}</p></div>
          <button class="btn btn-outline btn-sm" type="button" data-history-search="${App.escapeHtml(row.palabra)}">Consultar palabra</button>
        </article>`).join('')
      : '<div class="empty">Tu historial está vacío.</div>';
    container.querySelectorAll('[data-history-search]').forEach(button => {
      button.addEventListener('click', () => {
        resetSearchFields();
        searchInput().value = button.dataset.historySearch;
        search();
      });
    });
  } catch (error) {
    container.innerHTML = '<div class="empty">No se pudo cargar el historial.</div>';
    App.toast(`No se pudo cargar el historial: ${error.message}`);
  }
}

async function clearHistory() {
  if (!currentUser || !window.confirm('¿Deseas eliminar todo tu historial?')) return;
  try {
    await App.request('/api/usuario/historial', {method: 'DELETE'});
    App.toast('Historial eliminado.');
    await loadHistory();
  } catch (error) {
    App.toast(`No se pudo limpiar el historial: ${error.message}`);
  }
}

function loginRequiredMessage(message) {
  return `<div class="empty auth-required"><p>${App.escapeHtml(message)}</p><a class="btn btn-primary btn-sm" href="/login.html?next=${encodeURIComponent(location.pathname + location.search + location.hash)}">Ingresar</a></div>`;
}

// =====================================================================
// NAVEGACION TERRITORIAL
// Region natural -> Departamento -> Pueblo o comunidad -> Lengua -> Palabras
// Todos los datos provienen del backend; no hay datos simulados.
// =====================================================================

const territoryCache = new Map();
const territoryState = {region: null, departamento: null, pueblo: null, lengua: null};
const puebloTipoLabels = {
  PUEBLO_INDIGENA: 'Pueblo indígena',
  COMUNIDAD_LINGUISTICA: 'Comunidad lingüística',
  OTRA_COMUNIDAD_CULTURAL: 'Otra comunidad cultural'
};

// Evita solicitudes repetidas: cada URL se consulta una sola vez por sesion de pagina.
// Si la solicitud falla se elimina de la cache para permitir reintentar.
function cachedRequest(url) {
  if (!territoryCache.has(url)) {
    territoryCache.set(url, App.request(url).catch(error => {
      territoryCache.delete(url);
      throw error;
    }));
  }
  return territoryCache.get(url);
}

function territoryStage() {
  return document.getElementById('territoryStage');
}

function territoryLoading(message) {
  territoryStage().innerHTML = `<div class="empty territory-loading" role="status">${App.escapeHtml(message)}</div>`;
}

function territoryError(message, retry) {
  territoryStage().innerHTML = `<div class="empty territory-error" role="alert">
    <p>${App.escapeHtml(message)}</p>
    <button class="btn btn-outline btn-sm" type="button" data-territory-retry>Reintentar</button>
  </div>`;
  territoryStage().querySelector('[data-territory-retry]').addEventListener('click', retry);
}

function connectionMessage(error, what) {
  const offline = error instanceof TypeError || /fetch|network/i.test(error?.message || '');
  return offline
    ? `No hay conexión con el servidor al consultar ${what}. Verifica que el backend esté en ejecución.`
    : `No se pudo consultar ${what}: ${error.message}`;
}

function renderTerritoryTrail() {
  const trail = document.getElementById('territoryTrail');
  const steps = [{level: 'root', label: 'Regiones naturales'}];
  if (territoryState.region) steps.push({level: 'region', label: territoryState.region.nombre});
  if (territoryState.departamento) steps.push({level: 'departamento', label: territoryState.departamento.nombre});
  if (territoryState.pueblo) steps.push({level: 'pueblo', label: territoryState.pueblo.nombre});
  if (territoryState.lengua) steps.push({level: 'lengua', label: territoryState.lengua.nombre});
  trail.innerHTML = steps.map((step, index) => {
    const last = index === steps.length - 1;
    return last
      ? `<span class="territory-crumb is-current" aria-current="step">${App.escapeHtml(step.label)}</span>`
      : `<button class="territory-crumb" type="button" data-territory-level="${step.level}">${App.escapeHtml(step.label)}</button><span class="territory-sep" aria-hidden="true">›</span>`;
  }).join('');
  trail.querySelectorAll('[data-territory-level]').forEach(button => {
    button.addEventListener('click', () => goToTerritoryLevel(button.dataset.territoryLevel));
  });
}

function goToTerritoryLevel(level) {
  if (level === 'root') {
    Object.assign(territoryState, {region: null, departamento: null, pueblo: null, lengua: null});
    renderTerritoryRegions();
  } else if (level === 'region') {
    Object.assign(territoryState, {departamento: null, pueblo: null, lengua: null});
    renderTerritoryDepartments();
  } else if (level === 'departamento') {
    Object.assign(territoryState, {pueblo: null, lengua: null});
    renderTerritoryPeoples();
  } else if (level === 'pueblo') {
    territoryState.lengua = null;
    renderTerritoryLanguages();
  }
}

function loadTerritory() {
  if (territoryState.lengua) return renderTerritoryWords();
  if (territoryState.pueblo) return renderTerritoryLanguages();
  if (territoryState.departamento) return renderTerritoryPeoples();
  if (territoryState.region) return renderTerritoryDepartments();
  return renderTerritoryRegions();
}

async function renderTerritoryRegions() {
  renderTerritoryTrail();
  territoryLoading('Cargando regiones naturales…');
  try {
    const regionsData = await cachedRequest('/api/diccionario/regiones-naturales');
    if (!regionsData.length) {
      territoryStage().innerHTML = '<div class="empty">Aún no hay regiones naturales registradas en el catálogo.</div>';
      return;
    }
    territoryStage().innerHTML = `<div class="entity-grid territory-grid">${regionsData.map(region => `
      <article class="entity-card territory-card">
        <div class="entity-card-copy">
          <span class="detail-label">Región natural</span>
          <h2>${App.escapeHtml(region.nombre)}</h2>
          <p>${region.totalDepartamentos} departamento(s) o distrito(s) asociado(s).</p>
          <button class="btn btn-outline btn-sm" type="button" data-territory-region="${App.escapeHtml(region.id)}">Ver departamentos</button>
        </div>
      </article>`).join('')}</div>`;
    territoryStage().querySelectorAll('[data-territory-region]').forEach(button => {
      button.addEventListener('click', () => {
        territoryState.region = regionsData.find(item => String(item.id) === button.dataset.territoryRegion);
        renderTerritoryDepartments();
      });
    });
  } catch (error) {
    territoryError(connectionMessage(error, 'las regiones naturales'), renderTerritoryRegions);
  }
}

async function renderTerritoryDepartments() {
  renderTerritoryTrail();
  territoryLoading('Cargando departamentos…');
  try {
    const departments = await cachedRequest(`/api/diccionario/departamentos/catalogo?regionId=${encodeURIComponent(territoryState.region.id)}`);
    if (!departments.length) {
      territoryStage().innerHTML = '<div class="empty">No hay departamentos asociados a esta región.</div>';
      return;
    }
    territoryStage().innerHTML = `<div class="entity-grid territory-grid">${departments.map(department => `
      <article class="entity-card territory-card">
        <div class="entity-card-copy">
          <span class="detail-label">${department.tipoEntidad === 'DISTRITO_CAPITAL' ? 'Distrito Capital' : 'Departamento'}${department.codigoDane ? ` · DANE ${App.escapeHtml(department.codigoDane)}` : ''}</span>
          <h2>${App.escapeHtml(department.nombre)}</h2>
          <p>${App.escapeHtml(department.descripcionGeografica || 'Descripción geográfica pendiente de documentación.')}</p>
          <p class="territory-tags">${(department.regiones || []).map(name => `<span class="tag">${App.escapeHtml(name)}</span>`).join(' ')}</p>
          <button class="btn btn-outline btn-sm" type="button" data-territory-department="${App.escapeHtml(department.id)}">Ver pueblos y comunidades</button>
        </div>
      </article>`).join('')}</div>`;
    territoryStage().querySelectorAll('[data-territory-department]').forEach(button => {
      button.addEventListener('click', () => {
        territoryState.departamento = departments.find(item => String(item.id) === button.dataset.territoryDepartment);
        renderTerritoryPeoples();
      });
    });
  } catch (error) {
    territoryError(connectionMessage(error, 'los departamentos'), renderTerritoryDepartments);
  }
}

function departmentRelations() {
  return cachedRequest(`/api/diccionario/relaciones-territoriales?departamentoId=${encodeURIComponent(territoryState.departamento.id)}`);
}

async function renderTerritoryPeoples() {
  renderTerritoryTrail();
  territoryLoading('Cargando pueblos y comunidades…');
  try {
    const relations = await departmentRelations();
    const peoples = [];
    relations.forEach(relation => {
      let people = peoples.find(item => item.id === relation.puebloComunidadId);
      if (!people) {
        people = {id: relation.puebloComunidadId, nombre: relation.puebloComunidad, tipo: relation.puebloComunidadTipo, lenguas: []};
        peoples.push(people);
      }
      if (!people.lenguas.includes(relation.lengua)) people.lenguas.push(relation.lengua);
    });
    if (!peoples.length) {
      territoryStage().innerHTML = '<div class="empty">Todavía no hay pueblos o comunidades con una relación territorial documentada en este departamento.</div>';
      return;
    }
    peoples.sort((a, b) => a.nombre.localeCompare(b.nombre, 'es'));
    territoryStage().innerHTML = `<div class="entity-grid territory-grid">${peoples.map(people => `
      <article class="entity-card territory-card">
        <div class="entity-card-copy">
          <span class="detail-label">${App.escapeHtml(puebloTipoLabels[people.tipo] || 'Sin clasificar')}</span>
          <h2>${App.escapeHtml(people.nombre)}</h2>
          <p>Lengua(s): ${people.lenguas.map(App.escapeHtml).join(' · ')}</p>
          <button class="btn btn-outline btn-sm" type="button" data-territory-people="${App.escapeHtml(people.id)}">Ver lenguas</button>
        </div>
      </article>`).join('')}</div>`;
    territoryStage().querySelectorAll('[data-territory-people]').forEach(button => {
      button.addEventListener('click', () => {
        territoryState.pueblo = peoples.find(item => String(item.id) === button.dataset.territoryPeople);
        renderTerritoryLanguages();
      });
    });
  } catch (error) {
    territoryError(connectionMessage(error, 'los pueblos y comunidades'), renderTerritoryPeoples);
  }
}

function sourceLink(name, url) {
  if (!name && !url) return '<span class="muted">Sin fuente registrada.</span>';
  const label = App.escapeHtml(name || 'Consultar fuente');
  return url && /^https?:\/\//i.test(url)
    ? `${name ? `${label} · ` : ''}<a href="${App.escapeHtml(url)}" target="_blank" rel="noopener noreferrer">Consultar fuente</a>`
    : label;
}

async function renderTerritoryLanguages() {
  renderTerritoryTrail();
  territoryLoading('Cargando lenguas…');
  try {
    const [relations, people] = await Promise.all([
      departmentRelations(),
      cachedRequest(`/api/diccionario/pueblos-comunidades/catalogo/${encodeURIComponent(territoryState.pueblo.id)}`)
    ]);
    const languageRelations = relations.filter(relation => relation.puebloComunidadId === territoryState.pueblo.id);
    const peopleInfo = `<article class="territory-people-info">
      <span class="detail-label">${App.escapeHtml(people.tipoDescripcion || 'Pueblo o comunidad')}</span>
      <h2>${App.escapeHtml(people.nombre)}</h2>
      <p>${App.escapeHtml(people.descripcionCultural || 'No hay una descripción cultural documentada para este registro.')}</p>
      ${people.descripcionCultural ? `<p class="muted">Fuente: ${sourceLink(people.fuenteNombre, people.fuenteUrl)}</p>` : ''}
      ${people.observaciones ? `<p class="muted">${App.escapeHtml(people.observaciones)}</p>` : ''}
    </article>`;
    if (!languageRelations.length) {
      territoryStage().innerHTML = `${peopleInfo}<div class="empty">No hay lenguas relacionadas con este pueblo en el departamento seleccionado.</div>`;
      return;
    }
    territoryStage().innerHTML = `${peopleInfo}<div class="entity-grid territory-grid">${languageRelations.map(relation => `
      <article class="entity-card territory-card">
        <div class="entity-card-copy">
          <span class="detail-label">Lengua</span>
          <h2>${App.escapeHtml(relation.lengua)}</h2>
          <p>${App.escapeHtml(relation.observaciones || 'Sin observaciones registradas.')}</p>
          <p class="territory-source">Fuente: ${sourceLink(relation.fuenteNombre, relation.fuenteUrl)}</p>
          <button class="btn btn-outline btn-sm" type="button" data-territory-language="${App.escapeHtml(relation.lenguaId)}">Ver palabras</button>
        </div>
      </article>`).join('')}</div>`;
    territoryStage().querySelectorAll('[data-territory-language]').forEach(button => {
      button.addEventListener('click', () => {
        const relation = languageRelations.find(item => String(item.lenguaId) === button.dataset.territoryLanguage);
        territoryState.lengua = {id: relation.lenguaId, nombre: relation.lengua};
        renderTerritoryWords();
      });
    });
  } catch (error) {
    territoryError(connectionMessage(error, 'las lenguas'), renderTerritoryLanguages);
  }
}

async function renderTerritoryWords() {
  renderTerritoryTrail();
  territoryLoading('Cargando palabras…');
  try {
    const words = await cachedRequest(`/api/diccionario/palabras?lenguaId=${encodeURIComponent(territoryState.lengua.id)}`);
    territoryStage().innerHTML = `<div class="section-heading compact-heading"><div>
        <h3>Palabras en ${App.escapeHtml(territoryState.lengua.nombre)}</h3>
        <p>${words.length ? `${words.length} palabra(s) registrada(s).` : 'Esta lengua aún no tiene palabras documentadas en el diccionario.'}</p>
      </div></div>
      <div id="territoryWords" class="grid grid-3"></div>
      <div id="territoryWordDetail" class="directory-word-detail hidden"></div>`;
    renderDirectoryWords('territoryWords', 'territoryWordDetail', words);
  } catch (error) {
    territoryError(connectionMessage(error, 'las palabras'), renderTerritoryWords);
  }
}

// =====================================================================
// FICHA COMPLETA DE PALABRA
// Completa la ficha con departamento, region, pueblo, imagen, informacion
// cultural y fuente. Solo muestra datos documentados.
// =====================================================================

async function loadReferencia(root) {
  const box = root?.querySelector('[data-referencia-id]');
  if (!box) return;
  const title = '<span class="detail-label">Referencia externa</span>';
  try {
    const ref = await App.request(`/api/diccionario/palabras/${encodeURIComponent(box.dataset.referenciaId)}/referencia`);
    if (!ref.disponible) {
      box.innerHTML = `${title}<p class="muted">${App.escapeHtml(ref.mensaje || 'Sin referencia disponible.')}</p>`;
      return;
    }
    const link = ref.url
      ? `<a href="${App.escapeHtml(ref.url)}" target="_blank" rel="noopener noreferrer">Leer más en ${App.escapeHtml(ref.fuente)}</a>`
      : '';
    box.innerHTML = `${title}<p>${App.escapeHtml(ref.resumen)}</p>${link}<small class="muted">Fuente: ${App.escapeHtml(ref.fuente)}</small>`;
  } catch (error) {
    box.innerHTML = `${title}<p class="muted">No se pudo cargar la referencia.</p>`;
  }
}

async function enrichFicha(root) {
  loadReferencia(root);
  const container = root?.querySelector('[data-ficha-id]');
  if (!container) return;
  container.innerHTML = '<p class="muted">Cargando contexto territorial…</p>';
  try {
    const ficha = await cachedRequest(`/api/diccionario/palabras/${encodeURIComponent(container.dataset.fichaId)}/ficha`);
    const pueblo = ficha.pueblo;
    const list = values => values?.length ? values.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin relación territorial documentada.</span>';
    container.innerHTML = `
      <div class="ficha-territorial-grid">
        <article><span class="detail-label">Departamento(s)</span><p>${list(ficha.departamentos)}</p></article>
        <article><span class="detail-label">Región(es) natural(es)</span><p>${list(ficha.regiones)}</p></article>
        <article><span class="detail-label">Pueblo o comunidad</span><p>${pueblo
          ? `${App.escapeHtml(pueblo.nombre)} <small class="muted">(${App.escapeHtml(pueblo.tipoDescripcion || 'Sin clasificar')})</small>`
          : '<span class="muted">Sin pueblo vinculado en el catálogo.</span>'}</p></article>
        <article><span class="detail-label">Información cultural</span><p>${App.escapeHtml(ficha.informacionCultural || pueblo?.descripcionCultural || 'No hay información cultural documentada.')}</p></article>
        <article><span class="detail-label">Fuente documental</span><p>${ficha.fuenteNombre || ficha.fuenteUrl
          ? sourceLink(ficha.fuenteNombre, ficha.fuenteUrl)
          : (pueblo?.descripcionCultural ? sourceLink(pueblo.fuenteNombre, pueblo.fuenteUrl) : '<span class="muted">Sin fuente registrada para esta palabra.</span>')}</p></article>
        ${ficha.imagen ? `<figure class="ficha-imagen"><img class="entity-photo" src="${App.escapeHtml(ficha.imagen.imagenUrl)}" alt="Fotografía de ${App.escapeHtml(ficha.imagen.nombre)}" loading="lazy">
          <figcaption>${sourceLink(ficha.imagen.fuenteNombre, ficha.imagen.fuenteUrl)}</figcaption></figure>` : ''}
      </div>`;
  } catch (error) {
    container.innerHTML = `<p class="muted">No se pudo cargar el contexto territorial: ${App.escapeHtml(error.message)}</p>`;
  }
}
