async function initReportes() {
  const form = document.getElementById('reportForm');
  const wordSelect = document.getElementById('reportWord');
  const submitButton = document.getElementById('generateReport');

  form.addEventListener('submit', generateReport);

  try {
    const words = await App.request('/api/admin/palabras');
    wordSelect.innerHTML = words.length
      ? '<option value="" selected disabled>Selecciona una palabra…</option>' + words.map(word =>
          `<option value="${word.id}">${App.escapeHtml(word.espanol)} — ${App.escapeHtml(word.lengua?.nombre || 'Lengua no indicada')}</option>`
        ).join('')
      : '<option value="" selected disabled>No hay palabras disponibles</option>';
    wordSelect.value = '';
    submitButton.disabled = words.length === 0;
  } catch (error) {
    wordSelect.innerHTML = '<option value="">No se pudieron cargar las palabras</option>';
    showReportMessage(error.message);
  }
}

async function generateReport(event) {
  event.preventDefault();
  clearReportMessage();

  const wordId = document.getElementById('reportWord').value;
  const word = document.getElementById('reportWord').selectedOptions[0]?.textContent || '';
  const button = document.getElementById('generateReport');
  const progress = document.getElementById('reportProgress');

  if (!wordId) {
    showReportMessage('Selecciona una palabra para generar el reporte.');
    return;
  }

  button.disabled = true;
  progress.classList.remove('hidden');

  try {
    const pdf = await App.requestPdf(`/api/admin/reportes/palabras/${encodeURIComponent(wordId)}/pdf`);
    const objectUrl = URL.createObjectURL(pdf);
    const link = document.createElement('a');
    link.href = objectUrl;
    link.download = `reporte-${fileSlug(word)}-${wordId}.pdf`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000);
    App.toast('Reporte PDF descargado correctamente.');
  } catch (error) {
    showReportMessage(error.message);
  } finally {
    button.disabled = false;
    progress.classList.add('hidden');
  }
}

function fileSlug(value) {
  return value.normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-|-$/g, '') || 'palabra';
}

function showReportMessage(message) {
  const element = document.getElementById('reportMessage');
  element.textContent = message;
  element.className = 'form-message error';
}

function clearReportMessage() {
  const element = document.getElementById('reportMessage');
  element.textContent = '';
  element.className = 'form-message hidden';
}
