let adminUser = null;
let words = [];
let languages = [];
let categories = [];
let suggestions = [];
let conversionSuggestionId = null;

document.addEventListener('DOMContentLoaded', async () => {
  adminUser = await App.setupNav();
  if (!adminUser) { location.href = '/login.html?next=/admin.html'; return; }
  if (!['EDITOR', 'ADMINISTRADOR', 'SUPER_USUARIO'].includes(adminUser.rol)) { location.href = '/panel.html'; return; }

  const isSuperUser = adminUser.rol === 'SUPER_USUARIO';
  const canModerate = ['ADMINISTRADOR', 'SUPER_USUARIO'].includes(adminUser.rol);
  // Las fichas PDF son exclusivas del rol USUARIO (se descargan desde Categorias
  // en diccionario.html); por eso administracion no tiene panel de reportes.
  const canManageLanguages = canModerate;
  document.querySelectorAll('[data-language-admin]').forEach(el => el.classList.toggle('hidden', !canManageLanguages));
  document.querySelectorAll('[data-moderator-only]').forEach(el => el.classList.toggle('hidden', !canModerate));
  if (isSuperUser || adminUser.rol === 'EDITOR') {
    document.querySelector('.page-header .eyebrow').textContent = isSuperUser ? 'Superusuario' : 'Editor';
  }

  document.querySelectorAll('[data-panel]').forEach(b => b.onclick = () => openPanel(b.dataset.panel));
  document.querySelectorAll('[data-close-word]').forEach(b => b.onclick = closeWordModal);
  suggestionSearch.oninput = renderSuggestions;
  suggestionStatusFilter.onchange = renderSuggestions;
  const initialPanel = location.hash === '#sugerencias' && canModerate
    ? 'suggestions'
    : (location.hash === '#idiomas' && canManageLanguages ? 'languages' : 'words');

  wordForm.onsubmit = saveWord;
  newWord.onclick = () => openWordModal();
  adminSearchBtn.onclick = () => loadWords(adminSearch.value.trim());
  adminSearch.onkeydown = e => { if (e.key === 'Enter') { e.preventDefault(); loadWords(adminSearch.value.trim()); } };

  openPanel(initialPanel);
  const tasks = [loadLanguages(), loadWords()];
  if (canModerate) tasks.push(loadSuggestions());
  await Promise.all(tasks);
  // Acceso directo «Crear palabra» del panel: abre el formulario vacío.
  if (location.hash === '#nueva') openWordModal();
});

function openPanel(id) {
  document.querySelectorAll('.panel').forEach(p => p.classList.toggle('active', p.id === id));
  document.querySelectorAll('[data-panel]').forEach(b => b.classList.toggle('active', b.dataset.panel === id));
}

async function loadLanguages() {
  let regions;
  [languages, categories, regions] = await Promise.all([
    App.request('/api/diccionario/lenguas'),
    App.request('/api/diccionario/categorias'),
    App.request('/api/diccionario/regiones')
  ]);
  wordCategoryOptions.innerHTML = categories.map(category => `<option value="${App.escapeHtml(category)}"></option>`).join('');
  wordLanguage.innerHTML = languages.map(l => `<option value="${l.id}">${App.escapeHtml(l.nombre)} — ${App.escapeHtml(l.region)}</option>`).join('');
  wordRegion.innerHTML = '<option value="">Sin registrar</option>' + regions.map(region => `<option value="${region.id}">${App.escapeHtml(region.nombre)}</option>`).join('');
}

async function loadWords(q = '') {
  words = await App.request('/api/admin/palabras' + (q ? '?q=' + encodeURIComponent(q) : ''));
  wordRows.innerHTML = words.length ? words.map(p => `<tr>
    <td><b>${App.escapeHtml(p.espanol)}</b></td>
    <td>${App.escapeHtml(App.firstTranslation(p))}</td>
    <td>${App.escapeHtml(p.lengua.nombre)}</td>
    <td><span class="tag">${App.escapeHtml(p.categoria)}</span></td>
    <td><div class="actions"><button class="btn btn-outline btn-sm" onclick="editWord(${p.id})">Editar</button>${adminUser.rol === 'EDITOR' ? '' : `<button class="btn btn-danger btn-sm" onclick="deleteWord(${p.id})">Eliminar</button>`}</div></td>
  </tr>`).join('') : '<tr><td colspan="5" class="muted">No hay resultados.</td></tr>';
}

function openWordModal(p = null, suggestion = null) {
  conversionSuggestionId = suggestion?.id || null;
  wordModal.classList.remove('hidden');
  wordModalTitle.textContent = p ? 'Editar palabra' : (suggestion ? 'Revisar y aprobar sugerencia' : 'Agregar palabra');
  wordForm.querySelector('[type="submit"]').textContent = suggestion
    ? 'Aprobar y agregar al diccionario'
    : 'Guardar palabra';
  wordId.value = p?.id || '';
  wordSpanish.value = p?.espanol || suggestion?.palabraSugerida || '';
  wordCategory.value = p?.categoria || suggestion?.categoria || '';
  wordMeaning.value = p?.significado || suggestion?.significado || suggestion?.descripcion || '';
  wordLanguage.value = p?.lengua?.id || suggestion?.lenguaId || languages[0]?.id || '';
  wordCommunity.value = p?.puebloComunidad || '';
  wordRegion.value = p?.regionId || '';
  wordTranslation.value = p ? App.firstTranslation(p) : (suggestion?.posibleTraduccion || '');
  wordExample.value = p?.ejemplos?.[0] || suggestion?.ejemplo || '';
  audioUrl.value = p?.audios?.[0]?.urlAudio || '';
  audioFile.value = '';
  hideMessage();
}

function closeWordModal() {
  wordModal.classList.add('hidden');
  conversionSuggestionId = null;
  wordForm.querySelector('[type="submit"]').textContent = 'Guardar palabra';
}

function editWord(id) { openWordModal(words.find(w => w.id === id)); }

async function uploadAudioIfNeeded() {
  if (!audioFile.files.length) return audioUrl.value.trim();
  const fd = new FormData();
  fd.append('file', audioFile.files[0]);
  const result = await App.request('/api/admin/audio/upload', {method:'POST', body:fd});
  return result.url;
}

async function saveWord(e) {
  e.preventDefault(); hideMessage();
  const submitButton = wordForm.querySelector('[type="submit"]');
  const originalLabel = submitButton.textContent;
  if (conversionSuggestionId && !confirm('¿Confirmas aprobar esta sugerencia e incorporar la palabra al diccionario?')) return;
  submitButton.disabled = true;
  submitButton.textContent = conversionSuggestionId ? 'Aprobando…' : 'Guardando…';
  try {
    const uploaded = conversionSuggestionId ? '' : await uploadAudioIfNeeded();
    const langId = Number(wordLanguage.value);
    const payload = {
      espanol: wordSpanish.value.trim(),
      categoria: wordCategory.value.trim(),
      significado: wordMeaning.value.trim(),
      lenguaId: langId,
      puebloComunidad: wordCommunity.value.trim() || null,
      regionId: wordRegion.value ? Number(wordRegion.value) : null,
      traducciones: [{traduccion: wordTranslation.value.trim(), lenguaId: langId}],
      ejemplos: wordExample.value.trim() ? [wordExample.value.trim()] : [],
      audios: uploaded ? [{urlAudio: uploaded, tipo: 'pronunciación'}] : []
    };
    const id = wordId.value;
    const converted = conversionSuggestionId;
    if (converted) {
      await App.request(`/api/admin/sugerencias/${converted}/estado`, {
        method:'PATCH',
        body:JSON.stringify({
          estado:'APROBADA',
          palabraSugerida:payload.espanol,
          posibleTraduccion:wordTranslation.value.trim(),
          lenguaId:langId,
          categoria:payload.categoria,
          significado:payload.significado,
          ejemplo:wordExample.value.trim() || null,
          puebloComunidad:payload.puebloComunidad,
          regionId:payload.regionId
        })
      });
    } else {
      await App.request(id ? '/api/admin/palabras/' + id : '/api/admin/palabras', {
        method: id ? 'PUT' : 'POST', body: JSON.stringify(payload)
      });
    }
    closeWordModal();
    App.toast(id ? 'Palabra actualizada.' : (converted ? 'Sugerencia aprobada e incorporada al diccionario.' : 'Palabra registrada.'));
    const refresh = [loadWords(adminSearch.value.trim())];
    if (['ADMINISTRADOR', 'SUPER_USUARIO'].includes(adminUser?.rol)) {
      refresh.push(loadSuggestions());
    }
    await Promise.all(refresh);
  } catch (e) {
    showMessage(e.message);
  } finally {
    submitButton.disabled = false;
    submitButton.textContent = conversionSuggestionId ? originalLabel : 'Guardar palabra';
  }
}

async function deleteWord(id) {
  const p = words.find(x => x.id === id);
  if (!confirm(`¿Eliminar “${p?.espanol || 'esta palabra'}” y sus datos relacionados?`)) return;
  try {
    await App.request('/api/admin/palabras/' + id, {method:'DELETE'});
    App.toast('Palabra eliminada.');
    await loadWords(adminSearch.value.trim());
  } catch (e) { App.toast(e.message); }
}

async function loadSuggestions() {
  try {
    suggestions = await App.request('/api/admin/sugerencias');
    renderSuggestions();
  } catch (error) {
    adminSuggestions.innerHTML = `<div class="form-message error">${App.escapeHtml(error.message)}</div>`;
    App.toast(error.message);
  }
}

function renderSuggestions() {
  const count = estado => suggestions.filter(s => s.estado === estado).length;
  suggestionTotal.textContent = suggestions.length;
  suggestionPending.textContent = count('PENDIENTE');
  suggestionApproved.textContent = count('APROBADA');
  suggestionRejected.textContent = count('RECHAZADA');

  const query = suggestionSearch.value.trim().toLocaleLowerCase('es');
  const estado = suggestionStatusFilter.value;
  const filtered = suggestions.filter(s => {
    const matchesStatus = !estado || s.estado === estado;
    const searchable = [s.palabraSugerida, s.posibleTraduccion, s.lengua, s.categoria]
      .filter(Boolean).join(' ').toLocaleLowerCase('es');
    return matchesStatus && (!query || searchable.includes(query));
  });

  adminSuggestions.innerHTML = filtered.length ? filtered.map(s => `<div class="list-item">
    <div>
      <h4>${App.escapeHtml(s.palabraSugerida)} ${s.posibleTraduccion ? '→ ' + App.escapeHtml(s.posibleTraduccion) : ''}</h4>
      <p>Por ${App.escapeHtml(s.usuario)} • ${App.escapeHtml(s.lengua || 'Lengua no definida')} • <span class="status ${s.estado}">${s.estado}</span> • ${new Date(s.fechaCreacion).toLocaleString('es-CO')}</p>
      <p><strong>Significado:</strong> ${App.escapeHtml(s.significado || s.descripcion || 'Sin significado')}</p>
      ${s.ejemplo ? `<p><strong>Ejemplo:</strong> ${App.escapeHtml(s.ejemplo)}</p>` : ''}
      ${s.categoria ? `<p><strong>Categoría:</strong> ${App.escapeHtml(s.categoria)}</p>` : ''}
      ${s.motivoRechazo ? `<p class="form-message error"><strong>Motivo:</strong> ${App.escapeHtml(s.motivoRechazo)}</p>` : ''}
      ${s.revisadoPor ? `<p class="muted">Revisada por ${App.escapeHtml(s.revisadoPor)}${s.fechaRevision ? ' • ' + new Date(s.fechaRevision).toLocaleString('es-CO') : ''}</p>` : ''}
    </div>
    ${s.estado === 'PENDIENTE' ? `<div class="actions"><button class="btn btn-secondary btn-sm" onclick="convertSuggestion(${s.id})">Revisar y aprobar</button><button class="btn btn-danger btn-sm" onclick="changeSuggestion(${s.id},'RECHAZADA')">Rechazar</button></div>` : ''}
  </div>`).join('') : '<div class="empty">No hay sugerencias que coincidan con los filtros.</div>';
}

function convertSuggestion(id) {
  const s = suggestions.find(x => x.id === id);
  openWordModal(null, s);
}

async function changeSuggestion(id, estado) {
  const motivoRechazo = estado === 'RECHAZADA'
    ? prompt('Indica el motivo del rechazo:')
    : null;
  if (estado === 'RECHAZADA' && motivoRechazo === null) return;
  if (estado === 'RECHAZADA' && !motivoRechazo.trim()) {
    App.toast('El motivo del rechazo es obligatorio.');
    return;
  }
  try {
    await App.request(`/api/admin/sugerencias/${id}/estado`, {method:'PATCH', body:JSON.stringify({estado, motivoRechazo})});
    App.toast(estado === 'RECHAZADA' ? 'Sugerencia rechazada.' : 'Estado actualizado.');
    await loadSuggestions();
  } catch (e) { App.toast(e.message); }
}

function showMessage(msg) { wordMessage.textContent = msg; wordMessage.className = 'form-message error'; }
function hideMessage() { wordMessage.classList.add('hidden'); }
