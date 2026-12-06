let currentUser = null;
let currentResults = [];
let currentCategoryWords = [];
let activeCategory = null;
let categories = [];
let languages = [];
let communities = null;
let regions = null;

const viewIds = {
  home: 'homeView',
  categories: 'categoriesView',
  peoples: 'peoplesView',
  regions: 'regionsView',
  search: 'searchResults',
  favorites: 'favoritesView',
  history: 'historyView'
};

const hashSections = {
  home: 'diccionario',
  categories: 'categorias',
  peoples: 'pueblos',
  regions: 'regiones',
  favorites: 'favoritos',
  history: 'historial',
  search: 'diccionario'
};

document.addEventListener('DOMContentLoaded', async () => {
  currentUser = await App.setupNav();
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
    '#categorias': 'categories',
    '#pueblos': 'peoples',
    '#regiones': 'regions',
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
  if (name === 'peoples') loadPeople();
  if (name === 'regions') loadRegions();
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

async function loadDirectoryOptions() {
  try {
    [communities, regions] = await Promise.all([
      App.request('/api/diccionario/pueblos-comunidades'),
      App.request('/api/diccionario/regiones')
    ]);
    document.getElementById('peopleStat').textContent = communities.length;
    document.getElementById('regionStat').textContent = regions.length;
  } catch (error) {
    communities = [];
    regions = [];
    App.toast(`No se pudieron cargar los datos territoriales: ${error.message}`);
  }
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

async function loadPeople() {
  const container = document.getElementById('peopleList');
  if (communities === null) await loadDirectoryOptions();
  if (!communities?.length) {
    container.innerHTML = '<div class="empty">No hay pueblos o comunidades asociados a palabras registradas.</div>';
    return;
  }

  container.innerHTML = '<div class="empty">Cargando pueblos y comunidades…</div>';
  try {
    const cards = await Promise.all(communities.map(async community => {
      const words = await fetchFilteredWords({puebloComunidad: community});
      return `<article class="entity-card">
        <div class="verified-image-placeholder compact"><span aria-hidden="true">◇</span><strong>Imagen no disponible</strong><small>Sin imagen verificada</small></div>
        <div class="entity-card-copy"><span class="detail-label">Pueblo o comunidad</span><h2>${App.escapeHtml(community)}</h2><p>${words.length} palabra(s) asociada(s) en los registros.</p>
        <button class="btn btn-outline btn-sm" type="button" data-open-community="${App.escapeHtml(community)}">Explorar registros</button></div>
      </article>`;
    }));
    container.innerHTML = cards.join('');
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
  detail.classList.remove('hidden');
  detail.innerHTML = '<div class="empty">Cargando información registrada…</div>';
  try {
    const words = await fetchFilteredWords({puebloComunidad: community});
    const associatedRegions = uniqueValues(words.map(word => word.region));
    const associatedLanguages = uniqueValues(words.map(word => word.traducciones?.[0]?.lengua || word.lengua?.nombre));
    detail.innerHTML = `<div class="entity-detail-heading">
      <div><span class="eyebrow">Ficha territorial</span><h2>${App.escapeHtml(community)}</h2><p>${words.length} palabra(s) asociada(s) en los registros disponibles.</p></div>
      <div class="verified-image-placeholder compact"><span aria-hidden="true">◇</span><strong>Imagen no disponible</strong><small>No hay una imagen verificada para este registro.</small></div>
    </div>
    <div class="entity-facts">
      <article><span class="detail-label">Descripción cultural</span><p class="muted">No hay una descripción cultural registrada.</p></article>
      <article><span class="detail-label">Regiones asociadas</span><p>${associatedRegions.length ? associatedRegions.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin región asociada explícitamente.</span>'}</p></article>
      <article><span class="detail-label">Lenguas en sus registros</span><p>${associatedLanguages.length ? associatedLanguages.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin lenguas registradas.</span>'}</p></article>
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
  if (!regions?.length) {
    container.innerHTML = '<div class="empty">No hay regiones registradas.</div>';
    return;
  }

  container.innerHTML = '<div class="empty">Cargando regiones…</div>';
  try {
    const cards = await Promise.all(regions.map(async region => {
      const words = await fetchFilteredWords({regionId: region.id});
      const regionLanguages = languages.filter(language => language.region === region.nombre);
      return `<article class="entity-card">
        <div class="verified-image-placeholder compact"><span aria-hidden="true">◇</span><strong>Imagen no disponible</strong><small>Sin imagen verificada</small></div>
        <div class="entity-card-copy"><span class="detail-label">Región registrada</span><h2>${App.escapeHtml(region.nombre)}</h2>
        <p>${words.length} palabra(s) asociada(s) · ${regionLanguages.length} lengua(s) con esta región.</p>
        <button class="btn btn-outline btn-sm" type="button" data-open-region="${App.escapeHtml(region.id)}">Explorar región</button></div>
      </article>`;
    }));
    container.innerHTML = cards.join('');
    container.querySelectorAll('[data-open-region]').forEach(button => {
      button.addEventListener('click', () => {
        const region = regions.find(item => String(item.id) === button.dataset.openRegion);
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
  detail.innerHTML = '<div class="empty">Cargando información registrada…</div>';
  try {
    const words = await fetchFilteredWords({regionId: region.id});
    const associatedPeoples = uniqueValues(words.map(word => word.puebloComunidad));
    const regionLanguages = languages.filter(language => language.region === region.nombre).map(language => language.nombre);
    detail.innerHTML = `<div class="entity-detail-heading">
      <div><span class="eyebrow">Ficha regional</span><h2>${App.escapeHtml(region.nombre)}</h2><p>${words.length} palabra(s) asociada(s) explícitamente a esta región.</p></div>
      <div class="verified-image-placeholder compact"><span aria-hidden="true">◇</span><strong>Imagen no disponible</strong><small>No hay una imagen verificada para este registro.</small></div>
    </div>
    <div class="entity-facts">
      <article><span class="detail-label">Descripción geográfica</span><p class="muted">No hay una descripción geográfica registrada.</p></article>
      <article><span class="detail-label">Pueblos y comunidades</span><p>${associatedPeoples.length ? associatedPeoples.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin asociaciones explícitas en las palabras.</span>'}</p></article>
      <article><span class="detail-label">Lenguas relacionadas</span><p>${regionLanguages.length ? regionLanguages.map(App.escapeHtml).join(' · ') : '<span class="muted">Sin lenguas asociadas en los registros.</span>'}</p></article>
    </div>
    <div class="section-heading compact-heading"><div><h3>Palabras registradas</h3><p>La relación corresponde al campo de región de cada palabra.</p></div></div>
    <div id="regionRelatedWords" class="grid grid-3"></div>
    <div id="regionWordDetail" class="directory-word-detail hidden"></div>`;
    renderDirectoryWords('regionRelatedWords', 'regionWordDetail', words);
    detail.scrollIntoView({behavior: 'smooth', block: 'start'});
  } catch (error) {
    detail.innerHTML = '<div class="empty">No se pudo cargar la ficha de la región.</div>';
    App.toast(`No se pudo cargar la ficha: ${error.message}`);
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
