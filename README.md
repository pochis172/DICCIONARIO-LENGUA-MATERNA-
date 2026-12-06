# Diccionario Virtual de Lenguas Maternas

Aplicación **web** académica para consultar palabras en español y obtener su traducción a una lengua materna, con significado contextual, ejemplos y audio de pronunciación.

## Tecnologías

- Java 17
- Spring Boot 4.1.0
- Spring Web MVC / API REST
- Spring Data JPA
- MySQL
- HTML5, CSS3 y JavaScript
- Maven Wrapper

## Funciones incluidas

### Público
- Buscar palabra en español.
- Filtrar por lengua, categoría, pueblo/comunidad y región/territorio.
- Ver traducción, significado y ejemplos.
- Reproducir audio cuando exista.
- Explorar categorías.
- Registrarse e iniciar sesión.

### Usuario registrado
- Guardar y eliminar favoritos.
- Consultar y limpiar historial de búsquedas.
- Enviar sugerencias de nuevas palabras.
- Editar/eliminar sugerencias mientras estén pendientes.
- Consultar estado de la sugerencia.
- Consultar motivo y responsable de una decisión de moderación.
- Editar nombre y cambiar contraseña.

### Administrador
- Crear, consultar, editar y eliminar palabras.
- Gestionar traducción, significado, ejemplo, pueblo/comunidad y región de procedencia.
- Subir archivos de audio (MP3, WAV, OGG, M4A).
- Los audios se guardan en el directorio configurado por `AUDIO_STORAGE_DIR` (por defecto `uploads/audio`) y se sirven desde `/uploads/audio/**`. Los archivos subidos se limitan a 12 MB y se valida su firma de formato; no se aceptan rutas locales ni URLs arbitrarias como audio nuevo.
- Administrador y superusuario pueden moderar sugerencias; la aprobación publica la palabra y cambia el estado en una sola transacción.
- Rechazar una sugerencia requiere motivo; no se permite reabrir una propuesta ya revisada.

### Superusuario
- Consultar usuarios con búsqueda por nombre/correo y filtros por rol y estado.
- Cambiar roles y activar/desactivar cuentas.
- Consultar fecha de registro y estado sin exponer contraseñas.
- Los cambios de roles/estado y las decisiones de moderación se conservan en tablas de auditoría.
- Desactivar una cuenta conserva sus datos y revoca el acceso de tokens existentes.

## Base de datos

La implementación usa las entidades documentadas en el proyecto:

`roles`, `usuarios`, `regiones`, `lenguas`, `palabras`, `traducciones`, `ejemplos`, `audios`, `historial`, `favoritos`, `sugerencias`, `historial_moderacion_sugerencias` y `historial_administracion_usuarios`.

Las cuentas incluyen estado activo y fecha de registro. Las sugerencias conservan significado, ejemplo, categoría, motivo de rechazo y datos del revisor. Las palabras tienen procedencia opcional por pueblo/comunidad y región; las entradas antiguas permanecen válidas con esos campos vacíos. Hibernate actualiza el esquema mediante `spring.jpa.hibernate.ddl-auto=update`; antes de desplegar una versión sobre una base existente, se recomienda respaldarla y verificar la actualización aditiva del esquema.

### Notas de diseño

- La base de datos es MySQL, como indica el diagrama de componentes.
- Las traducciones se relacionan con `id_lengua`, porque el modelo entidad-relación no define una entidad `IDIOMA`.
- El significado y la categoría se guardan en `palabras`, según el diagrama de clases.
- La recuperación de contraseña por correo no está incluida: requiere un proveedor de correo y un flujo de tokens.

## Cómo abrirlo en Visual Studio Code

1. Extrae la carpeta `diccionario-lengua-materna`.
2. Abre **esa carpeta completa** en Visual Studio Code.
3. Verifica que Java 17 o superior esté instalado.
4. Inicia MySQL/XAMPP.
5. La configuración por defecto espera:

```text
Servidor: localhost
Puerto: 3306
Usuario: root
Contraseña: vacía
Base de datos: diccionario_lengua_materna
```

La base se crea automáticamente si el usuario de MySQL tiene permisos.

La aplicación necesita la variable `JWT_SECRET` (mínimo 32 caracteres) para firmar los tokens. En PowerShell:

```powershell
$env:JWT_SECRET="una-clave-larga-de-al-menos-32-caracteres"
.\mvnw.cmd spring-boot:run
```

### Descarga de fichas PDF

La descarga individual para el rol `USUARIO` se realiza en
`GET /api/usuario/palabras/{id}/pdf`. La aplicación principal obtiene los datos
del diccionario y solicita el documento al microservicio existente
`microservicio-reportes` en el puerto 8081. El microservicio escucha en
`127.0.0.1` por defecto y rechaza solicitudes de generación sin autenticación
interna.

Configura el mismo secreto aleatorio de al menos 32 caracteres mediante
`REPORTES_INTERNAL_TOKEN` en los dos procesos; no lo guardes en el repositorio
ni lo envíes al navegador. Genera un valor local una sola vez (por ejemplo,
concatenando dos GUID sin guiones) y usa ese mismo valor en ambas terminales:

```powershell
# Terminal 1, desde la raíz del proyecto
$env:REPORTES_INTERNAL_TOKEN="<secreto-aleatorio-compartido>"
.\mvnw.cmd -f microservicio-reportes\pom.xml spring-boot:run
```

```powershell
# Terminal 2, desde la raíz del proyecto
$env:JWT_SECRET="una-clave-larga-de-al-menos-32-caracteres"
$env:REPORTES_INTERNAL_TOKEN="<secreto-aleatorio-compartido>"
.\mvnw.cmd spring-boot:run
```

Si ambos servicios se ejecutan en contenedores distintos, configura
`REPORTS_BIND_ADDRESS` para que el microservicio escuche en la interfaz de red
privada y limita el puerto 8081 a esa red. La autenticación interna sigue
siendo obligatoria.

El PDF omite audios deliberadamente. El modelo actual no asocia imágenes ni
descripciones culturales/geográficas a las palabras, pueblos o regiones; esos
datos se identifican como no disponibles en vez de inventarse.

En despliegues con almacenamiento persistente, define `AUDIO_STORAGE_DIR` para apuntar a un directorio de archivos persistente y compartido por la instancia que sirve la aplicación.

Si tu MySQL tiene contraseña, define también `DB_PASSWORD` antes de iniciar:

```powershell
$env:DB_PASSWORD="TU_CONTRASEÑA"
```

Para probar sin MySQL puedes usar la base H2 local con el perfil `local` (no requiere `JWT_SECRET`):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Luego abre:

```text
http://localhost:8080
```

## Usuarios de demostración

Se crean al iniciar la aplicación. Todos usan la contraseña `123456`.

| Correo | Rol |
|---|---|
| kevin_administrador@diccionario.local | ADMINISTRADOR |
| alexis_superusuario@diccionario.local | SUPER_USUARIO |
| vanessa_editor@diccionario.local | EDITOR |
| karen_usuario@diccionario.local | USUARIO |

Cambia estas credenciales antes de usar el proyecto fuera de un entorno académico.

## Datos iniciales

Al iniciar por primera vez se crean algunos registros de demostración inspirados en los mockups del proyecto: Agua → Yaku, Casa → Wasi, Perro → Allku, Sol → Inti y Montaña → Urku, asociados a Quechua.

Estos registros y las ocho lenguas iniciales son datos de demostración, no un
catálogo exhaustivo de las lenguas de Colombia. El modelo actual distingue
regiones naturales, pero no registra departamentos, territorios ancestrales,
fuentes documentales ni perfiles culturales de pueblos. No se deben inferir
esas asociaciones a partir de la región de una lengua. Para completar ese
catálogo hace falta el listado documental de lenguas y departamentos citado en
los requisitos; no se recibió junto con esta solicitud.

## Estructura principal

```text
src/main/java/com/diccionario/lenguamaterna/
├── config/
├── controller/
├── dto/
├── entity/
├── repository/
├── service/
└── DiccionarioLenguaMaternaApplication.java

src/main/resources/static/
├── css/
├── js/
├── index.html
├── login.html
├── registro.html
├── perfil.html
├── admin.html
└── usuarios.html
```

## API principal

- `GET /api/diccionario/buscar?q=Agua`
- `GET /api/diccionario/palabras`
- `GET /api/diccionario/palabras?q=&categoria=&lenguaId=&puebloComunidad=&regionId=`
- `GET /api/diccionario/regiones`
- `GET /api/diccionario/pueblos-comunidades`
- `GET /api/diccionario/categorias`
- `GET /api/diccionario/lenguas`
- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/usuario/favoritos`
- `GET /api/usuario/historial`
- `GET /api/usuario/palabras/{id}/pdf` (solo USUARIO)
- `POST /api/sugerencias`
- `GET /api/sugerencias/mias`
- `GET /api/admin/palabras`
- `POST /api/admin/palabras`
- `POST /api/admin/audio/upload` (EDITOR, ADMINISTRADOR o SUPER_USUARIO)
- `GET /api/admin/sugerencias`
- `PATCH /api/admin/sugerencias/{id}/estado` (requiere ADMINISTRADOR o SUPER_USUARIO; aprobación atómica o rechazo con motivo)
- `GET /api/usuarios?q=&rol=&activo=` (solo SUPER_USUARIO)
- `PATCH /api/usuarios/{id}/rol` (solo SUPER_USUARIO)
- `PATCH /api/usuarios/{id}/estado` (solo SUPER_USUARIO)

## Documentación incluida

La carpeta `docs/diagramas/` contiene una copia de los archivos PlantUML suministrados y diagramas actualizados para la implementación web.
