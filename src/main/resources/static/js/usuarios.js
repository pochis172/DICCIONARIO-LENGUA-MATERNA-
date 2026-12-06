(() => {
  const rows = document.getElementById('userRows');
  const userCount = document.getElementById('userCount');
  const pageMessage = document.getElementById('pageMessage');
  const details = document.getElementById('userDetails');
  const modal = document.getElementById('userModal');
  const form = document.getElementById('userForm');
  const formMessage = document.getElementById('formMessage');
  const userId = document.getElementById('userId');
  const userName = document.getElementById('userName');
  const userEmail = document.getElementById('userEmail');
  const userPassword = document.getElementById('userPassword');
  const passwordField = document.getElementById('passwordField');
  const userRole = document.getElementById('userRole');
  const roleHelp = document.getElementById('roleHelp');
  const modalTitle = document.getElementById('userModalTitle');
  const search = document.getElementById('userSearch');
  const roleFilter = document.getElementById('userRoleFilter');
  const statusFilter = document.getElementById('userStatusFilter');

  let currentUser = null;
  let users = [];

  document.addEventListener('DOMContentLoaded', async () => {
    currentUser = await App.setupNav();

    if (!currentUser) {
      location.href = '/login.html?next=/usuarios.html';
      return;
    }

    if (currentUser.rol !== 'SUPER_USUARIO') {
      location.href = '/perfil.html';
      return;
    }

    document.getElementById('newUser').addEventListener('click', openCreateForm);
    document.getElementById('userSearchButton').addEventListener('click', loadUsers);
    roleFilter.addEventListener('change', loadUsers);
    statusFilter.addEventListener('change', loadUsers);
    search.addEventListener('keydown', event => {
      if (event.key === 'Enter') {
        event.preventDefault();
        loadUsers();
      }
    });
    document.getElementById('closeUserModal').addEventListener('click', closeForm);
    document.getElementById('cancelUserModal').addEventListener('click', closeForm);
    rows.addEventListener('click', handleUserAction);
    form.addEventListener('submit', saveUser);

    await loadUsers();
  });

  async function loadUsers() {
    try {
      const params = new URLSearchParams();
      if (search.value.trim()) params.set('q', search.value.trim());
      if (roleFilter.value) params.set('rol', roleFilter.value);
      if (statusFilter.value) params.set('activo', statusFilter.value);
      const query = params.toString();
      users = await App.request('/api/usuarios' + (query ? `?${query}` : ''));
      renderUsers();
    } catch (error) {
      showPageMessage(error.message, true);
      userCount.textContent = 'No se pudo cargar el listado.';
      rows.innerHTML = '<tr><td colspan="6">Error al cargar los usuarios.</td></tr>';
    }
  }

  function renderUsers() {
    userCount.textContent = `${users.length} usuario(s)`;
    rows.innerHTML = users.length
      ? users.map(user => {
          const ownAccount = user.id === currentUser.id;

          return `
            <tr>
              <td>${App.escapeHtml(user.nombre)}</td>
              <td>${App.escapeHtml(user.correo)}</td>
              <td>${App.escapeHtml(user.rol)}</td>
              <td><span class="tag">${user.activo ? 'Activa' : 'Inactiva'}</span></td>
              <td>${user.fechaRegistro ? new Date(user.fechaRegistro).toLocaleDateString('es-CO') : 'No disponible'}</td>
              <td>
                <div class="actions">
                  <button class="btn btn-outline btn-sm" data-user-action="view" data-user-id="${user.id}">Ver</button>
                  <button class="btn btn-secondary btn-sm" data-user-action="edit" data-user-id="${user.id}">Editar</button>
                  <button class="btn ${user.activo ? 'btn-danger' : 'btn-primary'} btn-sm" data-user-action="toggle-status" data-user-id="${user.id}" ${ownAccount ? 'disabled' : ''}>${user.activo ? 'Desactivar' : 'Activar'}</button>
                </div>
              </td>
            </tr>
          `;
        }).join('')
      : '<tr><td colspan="6">No hay usuarios que coincidan con los filtros.</td></tr>';
  }

  async function handleUserAction(event) {
    const button = event.target.closest('button[data-user-action]');
    if (!button) return;

    const user = users.find(
      item => item.id === Number(button.dataset.userId)
    );
    if (!user) return;

    if (button.dataset.userAction === 'view') {
      await showDetails(user.id);
    } else if (button.dataset.userAction === 'edit') {
      openEditForm(user);
    } else if (button.dataset.userAction === 'toggle-status') {
      await toggleStatus(user);
    }
  }

  async function showDetails(id) {
    try {
      const user = await App.request(`/api/usuarios/${id}`);
      details.innerHTML = `
        <div class="panel-title">
          <div>
            <h2>Información del usuario</h2>
            <p class="muted">ID ${App.escapeHtml(user.id)}</p>
          </div>
          <button class="btn btn-secondary btn-sm" type="button" data-close-details>Cerrar</button>
        </div>
        <p><strong>Nombre:</strong> ${App.escapeHtml(user.nombre)}</p>
        <p><strong>Correo:</strong> ${App.escapeHtml(user.correo)}</p>
        <p><strong>Rol:</strong> ${App.escapeHtml(user.rol)}</p>
        <p><strong>Estado:</strong> ${user.activo ? 'Activa' : 'Inactiva'}</p>
        <p><strong>Fecha de registro:</strong> ${user.fechaRegistro ? new Date(user.fechaRegistro).toLocaleString('es-CO') : 'No disponible'}</p>
      `;
      details.classList.remove('hidden');
      details.querySelector('[data-close-details]').addEventListener('click', () => {
        details.classList.add('hidden');
      });
      showPageMessage('', false);
    } catch (error) {
      showPageMessage(error.message, true);
    }
  }

  function openCreateForm() {
    form.reset();
    userId.value = '';
    modalTitle.textContent = 'Nuevo usuario';
    passwordField.classList.remove('hidden');
    userPassword.required = true;
    userRole.disabled = false;
    roleHelp.textContent = 'Puedes asignar cualquiera de los cuatro roles.';
    formMessage.classList.add('hidden');
    modal.classList.remove('hidden');
    userName.focus();
  }

  function openEditForm(user) {
    form.reset();
    userId.value = user.id;
    userName.value = user.nombre;
    userEmail.value = user.correo;
    userRole.value = user.rol;
    passwordField.classList.add('hidden');
    userPassword.required = false;
    userRole.disabled = user.id === currentUser.id;
    roleHelp.textContent = user.id === currentUser.id
      ? 'No puedes cambiar tu propio rol.'
      : 'Selecciona uno de los cuatro roles disponibles.';
    modalTitle.textContent = 'Editar usuario';
    formMessage.classList.add('hidden');
    modal.classList.remove('hidden');
    userName.focus();
  }

  function closeForm() {
    modal.classList.add('hidden');
    form.reset();
    formMessage.classList.add('hidden');
  }

  async function saveUser(event) {
    event.preventDefault();
    formMessage.classList.add('hidden');

    const id = userId.value;
    const currentTarget = id ? users.find(user => user.id === Number(id)) : null;
    if (!id) {
      const confirmed = confirm(
        `¿Confirmas crear la cuenta de ${userName.value.trim()} con el rol ${userRole.value}?`
      );
      if (!confirmed) return;
    } else if (currentTarget && userRole.value !== currentTarget.rol) {
      const confirmed = confirm(
        `Rol actual: ${currentTarget.rol}\nNuevo rol: ${userRole.value}\n\n¿Confirmas el cambio?`
      );
      if (!confirmed) return;
    }

    const payload = {
      nombre: userName.value.trim(),
      correo: userEmail.value.trim()
    };

    if (!id) {
      payload.contrasena = userPassword.value;
      payload.rol = userRole.value;
    } else if (Number(id) !== currentUser.id) {
      payload.rol = userRole.value;
    }

    try {
      await App.request(
        id ? `/api/usuarios/${id}` : '/api/usuarios',
        {
          method: id ? 'PATCH' : 'POST',
          body: JSON.stringify(payload)
        }
      );
      closeForm();
      showPageMessage(
        id ? 'Usuario actualizado.' : 'Usuario creado.',
        false
      );
      await loadUsers();
    } catch (error) {
      formMessage.textContent = error.message;
      formMessage.className = 'form-message error';
    }
  }

  async function toggleStatus(user) {
    if (user.id === currentUser.id) {
      showPageMessage('No puedes desactivar tu propia cuenta.', true);
      return;
    }

    const accion = user.activo ? 'desactivar' : 'activar';
    const confirmed = confirm(`¿Confirmas ${accion} la cuenta de ${user.nombre}? Sus registros se conservarán.`);
    if (!confirmed) return;

    try {
      await App.request(`/api/usuarios/${user.id}/estado`, {
        method: 'PATCH',
        body: JSON.stringify({activo: !user.activo})
      });
      details.classList.add('hidden');
      showPageMessage(`Cuenta ${user.activo ? 'desactivada' : 'activada'}.`, false);
      await loadUsers();
    } catch (error) {
      showPageMessage(error.message, true);
    }
  }

  function showPageMessage(text, isError) {
    if (!text) {
      pageMessage.classList.add('hidden');
      return;
    }

    pageMessage.textContent = text;
    pageMessage.className = `form-message ${isError ? 'error' : 'success'}`;
  }
})();
