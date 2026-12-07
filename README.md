# Diccionario de Lenguas Maternas de Colombia

Aplicación web académica para consultar palabras en español y su traducción a lenguas maternas de Colombia, con significado, ejemplos, audio de pronunciación, contexto territorial (región natural → departamento → pueblo o comunidad → lengua) y fichas PDF.

## 1. Arquitectura

```text
Navegador (HTML + CSS + JavaScript, src/main/resources/static)
   │  HTTP + JWT (Authorization: Bearer ...)
   ▼
Backend principal · Spring Boot · puerto 8080
   ├─ Spring Security + JWT (roles USUARIO, EDITOR, ADMINISTRADOR, SUPER_USUARIO)
   ├─ Spring Data JPA / Hibernate ──► MySQL (H2 en pruebas y perfil local)
   ├─ Archivos subidos: uploads/audio y uploads/images
   │
   │  HTTP interno + cabecera X-Internal-Token (nunca llega al navegador)
   ▼
microservicio-reportes · Spring Boot + PDFBox · puerto 8081 (escucha en 127.0.0.1)
```

Capas del backend (`src/main/java/com/diccionario/lenguamaterna/`): `config/` (seguridad, errores, recursos), `controller/`, `dto/`, `entity/`, `repository/`, `security/` (JWT) y `service/` (lógica e inicializadores de catálogos).

## 2. Tecnologías

| Componente | Versión / detalle |
|---|---|
| Java | 17 como versión de compilación (`java.version` en `pom.xml`); verificado también con JDK 25 |
| Spring Boot | 4.1.0 (Web MVC, Security, Data JPA, Validation) |
| JWT | jjwt 0.12.6 |
| Base de datos | MySQL (producción); H2 (pruebas y perfil `local`) |
| PDF | Apache PDFBox 3.0.8 (microservicio) |
| Frontend | HTML5, CSS3, JavaScript sin frameworks |
| Construcción | Maven Wrapper (`mvnw.cmd`) |

## 3. Instalación de Java

1. Instala un JDK 17 o superior (por ejemplo, Eclipse Temurin).
2. Comprueba la instalación en PowerShell:

```powershell
java -version
```

No hace falta instalar Maven: el proyecto usa `mvnw.cmd`.

## 4. MySQL y base de datos

Configuración por defecto (`src/main/resources/application.properties`):

```text
Servidor: localhost   Puerto: 3306   Usuario: root   Contraseña: vacía
Base de datos: diccionario_lengua_materna
```

La URL incluye `createDatabaseIfNotExist=true`, por lo que la base se crea sola si el usuario tiene permisos. Si prefieres crearla manualmente:

```sql
CREATE DATABASE diccionario_lengua_materna CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Usa `utf8mb4` para conservar tildes, eñes y caracteres como la ë de *Kamëntsá*.

Hibernate actualiza el esquema con `ddl-auto=update` (cambios aditivos: columnas nuevas como `codigo_dane`, `tipo_entidad`, `codigo_region_natural`, `tipo`, `descripcion_cultural`, `fuente_nombre`, `fuente_url`, `informacion_cultural`). **Respalda la base antes de actualizar una instalación existente.** Ningún inicializador borra ni vacía tablas.

### 4.1 Actualizar una base existente (migración)

Una base creada con una versión anterior del proyecto (sin flujo editorial ni catálogos territoriales) se actualiza sola al primer arranque. Procedimiento recomendado:

1. Respaldo previo (obligatorio):
   ```powershell
   mysqldump -u root -p --default-character-set=utf8mb4 --routines --triggers diccionario_lengua_materna > respaldo_antes_de_migrar.sql
   ```
2. (Opcional, recomendado) Probar primero sobre una copia: crear otra base, importar el respaldo y arrancar con `--spring.datasource.url=jdbc:mysql://localhost:3306/<copia>?...`.
3. Arrancar el backend normalmente.

Qué cambia (verificado sobre una copia de la base original):

- **Tablas nuevas:** `historial_editorial_palabras`, `propuestas_territoriales`, `catalogo_imagenes`.
- **Columnas nuevas** (todas añadidas con `ALTER TABLE … ADD COLUMN`): en `palabras`, estado editorial, autoría, fechas, revisión, observaciones, información cultural y fuente; en `departamentos`, `codigo_dane` y `tipo_entidad`; en `regiones`, `codigo_region_natural`; en `pueblos_comunidades`, tipo, descripción cultural, observaciones y fuente.
- **Índices únicos** nuevos o recreados por Hibernate en los catálogos.
- **Datos agregados** (solo si no existen): roles EDITOR y SUPER_USUARIO, las cuatro cuentas de demostración, los 33 departamentos, regiones naturales, pueblos y relaciones territoriales con su fuente.
- **No cambia:** usuarios ni contraseñas existentes, palabras, traducciones, ejemplos, favoritos, historial ni sugerencias. No hay `DROP TABLE`, `DROP COLUMN` ni borrado de filas. Las palabras anteriores, sin estado editorial, se tratan como publicadas.

Con MariaDB (XAMPP) Hibernate muestra el aviso `HHH000511` sobre la versión `5.5.5-10.x`: es el prefijo de versión que informa MariaDB; el sistema funciona normalmente.

`database/schema.sql` es el esquema académico original (11 tablas) y no incluye las tablas del flujo editorial; el esquema vigente lo genera JPA a partir de las entidades.

## 5. Variables de entorno

| Variable | Obligatoria | Usada por | Descripción |
|---|---|---|---|
| `JWT_SECRET` | Sí (salvo perfil `local`) | Backend | Clave para firmar tokens. Mínimo 32 caracteres. Sin ella el backend no inicia. |
| `JWT_EXPIRATION_MS` | No (3600000) | Backend | Duración del token en milisegundos. |
| `DB_URL` | No | Backend | URL JDBC de MySQL. |
| `DB_USER` | No (`root`) | Backend | Usuario de MySQL. |
| `DB_PASSWORD` | No (vacía) | Backend | Contraseña de MySQL. |
| `MICROSERVICIO_REPORTES_URL` | No (`http://localhost:8081`) | Backend | Dirección del microservicio PDF. |
| `MICROSERVICIO_REPORTES_TOKEN` | Sí para PDF | Backend **y** microservicio | Secreto interno compartido (mínimo 32 caracteres). También se acepta el nombre anterior `REPORTES_INTERNAL_TOKEN`. |
| `REPORTS_BIND_ADDRESS` | No (`127.0.0.1`) | Microservicio | Interfaz de red en la que escucha. |
| `AUDIO_STORAGE_DIR` | No (`uploads/audio`) | Backend | Carpeta de audios. |
| `IMAGE_STORAGE_DIR` | No (`uploads/images`) | Backend | Carpeta de fotografías de catálogos. |

Ejemplo **sin secretos reales** (genera tus propios valores y no los subas a GitHub):

```powershell
$env:JWT_SECRET = "<clave-aleatoria-de-al-menos-32-caracteres>"
$env:MICROSERVICIO_REPORTES_TOKEN = "<otro-secreto-aleatorio-de-al-menos-32-caracteres>"
$env:DB_PASSWORD = "<tu-contraseña-de-mysql-si-tiene>"
```

Una forma de generar un valor aleatorio en PowerShell: `[guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')`.

El proyecto no usa archivo `.env`: las variables se definen en la terminal o en el sistema.

## 6. Ejecución

### 6.1 Compilar

```powershell
.\mvnw.cmd -e package
.\mvnw.cmd -f microservicio-reportes\pom.xml package
```

Generan `target\diccionario-lengua-materna-0.0.1-SNAPSHOT.jar` y `microservicio-reportes\target\microservicio-reportes-0.0.1-SNAPSHOT.jar`.

### 6.2 Iniciar el microservicio PDF (terminal 1)

```powershell
$env:MICROSERVICIO_REPORTES_TOKEN = "<secreto-compartido>"
java -jar microservicio-reportes\target\microservicio-reportes-0.0.1-SNAPSHOT.jar
```

Comprobación: `http://localhost:8081/api/reportes/health`.

### 6.3 Iniciar el backend (terminal 2)

```powershell
$env:JWT_SECRET = "<clave-de-al-menos-32-caracteres>"
$env:MICROSERVICIO_REPORTES_TOKEN = "<el-mismo-secreto-compartido>"
java -jar target\diccionario-lengua-materna-0.0.1-SNAPSHOT.jar
```

Sin MySQL, puedes usar la base H2 local (archivo `data/diccionario-local`) con el perfil `local`, que incluye una clave JWT solo para desarrollo:

```powershell
java -jar target\diccionario-lengua-materna-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

### 6.4 Acceder al frontend

Abre `http://localhost:8080`.

| Página | Acceso | Contenido |
|---|---|---|
| `index.html` | Público | Portada: presentación del programa. «Explorar Diccionario» y «Conocer los Pueblos» llevan al inicio de sesión o al registro. No consume ningún endpoint privado. |
| `login.html`, `registro.html` | Público | Tras ingresar se abre `panel.html` (o la ruta interna pedida en `?next=`; se rechazan destinos externos). |
| `panel.html` | Con sesión | Panel propio de cada rol: Karen (USUARIO), Vanessa (EDITOR), Kevin (ADMINISTRADOR) y Alexis (SUPER_USUARIO), con su menú, estadísticas y secciones. |
| `diccionario.html` | Con sesión | Diccionario: búsqueda, categorías, pueblos, regiones, territorio, favoritos e historial (estos dos solo para USUARIO). |
| `perfil.html` | Con sesión | Datos de la cuenta y sugerencias; favoritos e historial solo para USUARIO. |
| `admin.html` | EDITOR, ADMINISTRADOR, SUPER_USUARIO | Gestión de palabras, traducciones, ejemplos y audios; lenguas y moderación (ADMINISTRADOR y SUPER_USUARIO). |
| `usuarios.html` | SUPER_USUARIO | Administración completa de usuarios y roles. |

Las páginas HTML son plantillas sin datos; toda la información se obtiene de endpoints protegidos, así que abrir una página sin permiso no expone contenido.

## 7. Roles y permisos

Los permisos se aplican en el backend con `@PreAuthorize` (y reglas adicionales en los servicios); los menús del frontend solo reflejan esas reglas. Sin token se responde **401**; con token pero sin permiso, **403**. Los permisos **no se heredan** entre roles.

Cerrar sesión (`POST /api/auth/logout`) revoca el token en el servidor: deja de servir aunque no haya expirado. La lista de tokens revocados está en memoria, así que un reinicio del backend la vacía (los tokens siguen limitados por `JWT_EXPIRATION_MS`).

| Funcionalidad | USUARIO | EDITOR | ADMINISTRADOR | SUPER_USUARIO |
|---|:-:|:-:|:-:|:-:|
| Consultar diccionario, buscar, escuchar audios, consultar fichas y catálogos | ✔ | ✔ | ✔ | ✔ |
| Favoritos e historial personal | ✔ | 403 | 403 | 403 |
| Descargar ficha PDF | ✔ | 403 | 403 | 403 |
| Crear y editar contenido (palabras, audios, imágenes, fichas) | 403 | ✔ (queda en borrador) | ✔ (publicación directa) | ✔ (publicación directa) |
| Enviar a revisión | 403 | ✔ | 403 | ✔ |
| Aprobar o rechazar publicaciones | 403 | 403 | ✔ (no las propias) | ✔ (no las propias) |
| Catálogos (departamentos, pueblos, relaciones, lenguas) | 403 | Solo proponer | ✔ | ✔ |
| Revisar propuestas territoriales | 403 | 403 | ✔ (no las propias) | ✔ |
| Cuentas (`/api/admin/cuentas`) | 403 | 403 | Limitado: solo USUARIO y EDITOR | ✔ |
| Administración completa de usuarios y roles (`/api/usuarios/**`) | 403 | 403 | 403 | ✔ |
| Auditoría (solo lectura) | 403 | 403 | ✔ | ✔ |
| Configuración crítica (`/api/super/sistema`) | 403 | 403 | 403 | ✔ |
| Respaldos (`/api/super/respaldos/catalogo`) | 403 | 403 | 403 | ✔ |

Restricciones adicionales comprobadas en el backend:

- Un ADMINISTRADOR no puede modificar su propia cuenta, ni cuentas ADMINISTRADOR o SUPER_USUARIO, ni asignar esos roles (no puede elevar privilegios).
- Nadie aprueba ni rechaza contenido que haya creado o modificado; se revisa todo el historial, no solo la última modificación.
- Para rechazar contenido o una propuesta se exigen observaciones.

### Flujo editorial

```text
EDITOR crea o modifica ─► BORRADOR ─► enviar a revisión ─► EN_REVISION ─┬─► aprobar ─► PUBLICADA (visible para USUARIO)
                                 ▲                                       └─► rechazar (con observaciones) ─► RECHAZADA
                                 └──────────── el editor corrige y vuelve a enviar ◄────────────────────────────┘
```

- Cada palabra registra estado, creador, fecha de creación, último modificador, fecha de modificación, revisor, fecha de revisión y observaciones.
- Cada acción queda en `historial_editorial_palabras` (no se edita ni se elimina).
- Las palabras registradas antes de este flujo (sin estado) se consideran publicadas.
- USUARIO solo ve contenido publicado: un borrador responde 404 en `/api/diccionario/palabras/{id}` y no aparece en búsquedas.

| Método y ruta | Roles |
|---|---|
| `GET /api/panel/resumen` | Cualquier rol (estadísticas propias del rol) |
| `GET /api/editorial/palabras?estado=` | EDITOR (solo su contenido), ADMINISTRADOR, SUPER_USUARIO |
| `POST /api/editorial/palabras/{id}/enviar-revision` | EDITOR, SUPER_USUARIO |
| `POST /api/editorial/palabras/{id}/revision` `{decision: APROBAR\|RECHAZAR, observaciones}` | ADMINISTRADOR, SUPER_USUARIO |
| `GET /api/editorial/palabras/{id}/historial` | EDITOR, ADMINISTRADOR, SUPER_USUARIO |
| `POST /api/editorial/propuestas-territoriales` | EDITOR, SUPER_USUARIO |
| `GET /api/editorial/propuestas-territoriales` | EDITOR (las suyas), ADMINISTRADOR, SUPER_USUARIO |
| `PATCH /api/editorial/propuestas-territoriales/{id}/revision` | ADMINISTRADOR, SUPER_USUARIO |
| `GET /api/admin/cuentas`, `PATCH /api/admin/cuentas/{id}/estado`, `PATCH /api/admin/cuentas/{id}/rol` | ADMINISTRADOR (limitado), SUPER_USUARIO |
| `GET /api/admin/auditoria`, `GET /api/admin/actividad-reciente` | ADMINISTRADOR, SUPER_USUARIO |
| `GET /api/super/sistema` (sin secretos), `GET /api/super/respaldos/catalogo` | SUPER_USUARIO |

Cuentas de demostración (se crean **solo si no existen**; un reinicio ya no restablece contraseñas ni roles modificados). Contraseña inicial: `123456`.

| Correo | Rol |
|---|---|
| karen_usuario@diccionario.local | USUARIO |
| vanessa_editor@diccionario.local | EDITOR |
| kevin_administrador@diccionario.local | ADMINISTRADOR |
| alexis_superusuario@diccionario.local | SUPER_USUARIO |

Cambia estas contraseñas antes de usar el proyecto fuera del entorno académico.

## 8. Catálogos territoriales

Al iniciar, cuatro inicializadores se ejecutan en orden y son **idempotentes** (pueden ejecutarse muchas veces sin duplicar ni destruir datos):

1. `DepartamentoCatalogoInitializer`: seis regiones naturales (Amazonía, Andina, Caribe, Insular, Orinoquía, Pacífica), 32 departamentos y Bogotá D. C. como `DISTRITO_CAPITAL`. Identificador natural: código DIVIPOLA del DANE. Si una región equivalente ya existe (por ejemplo «Amazónica» o «Región Andina») se reutiliza y no se duplica.
2. `PuebloCatalogoInitializer`: 32 registros clasificados como `PUEBLO_INDIGENA`, `COMUNIDAD_LINGUISTICA` u `OTRA_COMUNIDAD_CULTURAL`. *Palenquero* y *Creole sanandresano* se conservan como `COMUNIDAD_LINGUISTICA` (no como pueblos indígenas).
3. `RelacionTerritorialCatalogoInitializer`: relaciones Departamento → Pueblo → Lengua localizadas por código DANE y nombre normalizado (sin IDs fijos). Si falta un registro, la relación se omite y se registra en el log.
4. `RelacionTerritorialFuentesInitializer`: completa la fuente solo en relaciones que no tengan URL de fuente.

Reglas de preservación: no se renombran registros; las regiones de un departamento, su descripción, el tipo de un pueblo y las fuentes de una relación **solo se completan si están vacías**. Las ediciones manuales se respetan.

### Endpoints de consulta (requieren sesión, cualquier rol)

| Método y ruta | Parámetros |
|---|---|
| `GET /api/diccionario/regiones-naturales` | — |
| `GET /api/diccionario/departamentos/catalogo` | `regionId` (opcional) |
| `GET /api/diccionario/departamentos/catalogo/{id}` | — |
| `GET /api/diccionario/pueblos-comunidades/catalogo` | `tipo` (opcional) |
| `GET /api/diccionario/pueblos-comunidades/catalogo/{id}` | — |
| `GET /api/diccionario/relaciones-territoriales` | `departamentoId`, `puebloId`, `lenguaId` (combinables) |
| `GET /api/diccionario/palabras/{id}/ficha` | — |

Un filtro con un ID inexistente responde 404; un ID con formato inválido, 400.

### Endpoints de edición

- ADMINISTRADOR y SUPER_USUARIO: `POST/PUT /api/admin/departamentos`, `POST/PUT /api/admin/pueblos-comunidades`, `POST /api/admin/relaciones-territoriales` (409 si la relación ya existe, 404 si una referencia no existe) y `POST/PUT/PATCH /api/admin/lenguas`.
- EDITOR: no edita catálogos (403); propone cambios con `POST /api/editorial/propuestas-territoriales`.
- EDITOR, ADMINISTRADOR y SUPER_USUARIO: `PATCH /api/admin/palabras/{id}/documentacion` (información cultural y fuente; la información cultural exige fuente). Si lo hace un EDITOR, la palabra vuelve a borrador.

### Navegación en el frontend

Menú **Territorio** en `diccionario.html`: Región natural → Departamento → Pueblo o comunidad → Lengua → Palabras. Usa solo datos del backend, muestra estados de carga, mensajes sin resultados y errores de conexión con opción de reintentar, y guarda en memoria cada consulta para no repetirla. Cada ficha de palabra muestra además departamento(s), región(es), pueblo, información cultural, fuente e imagen cuando existen.

### Fuentes documentales verificadas

| Relación | Fuente | Página |
|---|---|---|
| Inga en Putumayo, Nariño, Caquetá y Cauca (Bota Caucana) | Ministerio de Cultura, *Perfil de lengua Inga* | p. 1 |
| Kamëntsá (Sibundoy), Siona, Kofán y Awá en Putumayo; Kofán en Nariño | Ministerio de Cultura, *Biblioteca de Lenguas Vivas*, Vol. IV, Tomo 2, «La minga por la vida de las lenguas» | p. 63 |
| Awá / awapit en Nariño | Misma obra | p. 62-63 |

## 9. Audios

- Carga: `POST /api/admin/audio/upload` (EDITOR, ADMINISTRADOR, SUPER_USUARIO). MP3, WAV, OGG o M4A; máximo 12 MB; se valida la firma binaria del archivo (no solo la extensión).
- Reproducción: desde `/uploads/audio/**`. El reproductor aparece en la sección **Categorías** y en «Audios y pronunciación» del panel.
- Protección: la carga exige rol editorial y valida el archivo; los datos que enlazan cada audio con su palabra solo se entregan con sesión y solo para contenido publicado (USUARIO). Los archivos de `/uploads/**` se sirven sin token porque las etiquetas `<audio>` e `<img>` del navegador no envían la cabecera `Authorization`; sus nombres no se exponen fuera de los endpoints protegidos.
- Las rutas de audio de una palabra solo aceptan archivos cargados por el formulario (no URLs arbitrarias).

Las fotografías de catálogo (`/api/admin/catalogo/imagenes/{PUEBLO|REGION}/{id}`) aceptan JPG, PNG, WEBP o GIF hasta 12 MB y también verifican la firma binaria. Registra siempre la fuente y respeta la licencia de cada imagen.

## 10. Fichas PDF

- Ruta oficial: `GET /api/usuario/palabras/{id}/pdf` (solo USUARIO). El botón «Descargar ficha PDF» aparece en la ficha de la sección Categorías.
- `GET /api/admin/reportes/palabras/{id}/pdf` se conserva por compatibilidad, con la misma política y el mismo servicio; está marcada como obsoleta y el frontend ya no la usa.
- El backend envía al microservicio la cabecera `X-Internal-Token`; el microservicio rechaza con 401 cualquier generación sin ese secreto. El navegador nunca recibe el secreto.
- Si el microservicio no responde: 503; si rechaza la solicitud: 502. El frontend comprueba que la respuesta empiece por `%PDF-` antes de descargarla.

## 11. Pruebas

```powershell
.\mvnw.cmd test
.\mvnw.cmd -f microservicio-reportes\pom.xml test
.\mvnw.cmd -e package
.\mvnw.cmd -f microservicio-reportes\pom.xml package
git diff --check
```

Las pruebas usan H2 en memoria (perfil `test`) y no tocan MySQL. Cubren catálogos (consultas, filtros, duplicados, referencias inexistentes, idempotencia y preservación de cambios manuales), seguridad por roles, flujo editorial (borrador, revisión, rechazo con observaciones, aprobación, prohibición de autoaprobación e historial), propuestas territoriales, administración limitada de cuentas, auditoría, funciones exclusivas del SUPER_USUARIO, favoritos e historial exclusivos de USUARIO, resumen del panel por rol, portada pública, administración de usuarios, PDF, autenticación interna del microservicio, validación de audios e imágenes, manejo de errores y la integración de endpoints del frontend.

## 12. Solución de errores comunes

| Síntoma | Causa probable | Solución |
|---|---|---|
| El backend no inicia: `Could not resolve placeholder 'JWT_SECRET'` | Falta la variable | Define `JWT_SECRET` o usa el perfil `local`. |
| `Communications link failure` | MySQL apagado o puerto distinto | Inicia MySQL/XAMPP o ajusta `DB_URL`. |
| `Access denied for user 'root'` | Contraseña de MySQL | Define `DB_PASSWORD`. |
| PDF: «requiere un secreto interno de al menos 32 caracteres» (503) | Falta `MICROSERVICIO_REPORTES_TOKEN` en el backend | Defínelo en ambos procesos con el mismo valor. |
| PDF: «El microservicio de reportes no está disponible» (503) | Microservicio detenido | Inicia el microservicio (sección 6.2). |
| PDF: «rechazó la generación» (502) | Secretos distintos en los dos procesos | Usa exactamente el mismo valor. |
| PDF: 403 | El rol no es USUARIO | Política del proyecto: solo USUARIO descarga fichas. |
| Tildes mal mostradas (`Ã±`) | Base o consola sin UTF-8 | Crea la base con `utf8mb4`; en PowerShell usa `chcp 65001`. |
| Puerto 8080 u 8081 ocupado | Otra instancia en ejecución | Detén la otra instancia o define `PORT`. |

## 13. Pendientes que dependen de fuentes externas

- **Palabras Inga verificadas:** el objetivo es incorporar hasta cinco palabras Inga de Putumayo con su fuente. Los documentos verificados disponibles (perfil Inga y volumen «La minga…») no incluyen vocabulario Inga con traducción, y el *Diccionario Inga* de SIL no pudo descargarse para verificarlo. No se agregaron palabras para no inventar contenido. Procedimiento para completarlo: crear la palabra desde `admin.html` y registrar su fuente con `PATCH /api/admin/palabras/{id}/documentacion`.
- **Fuentes del Banco de Contenidos (`bancodecontenidos.mincultura.gov.co/palabradulce/...`)**: su contenido se genera en el navegador y no pudo verificarse automáticamente. Las bases existentes que ya tengan esas URLs las conservan; las instalaciones nuevas usan las fuentes verificadas de la tabla anterior.
- **Regiones naturales por departamento:** asignación inicial editable. Conviene validarla contra la clasificación del IGAC.
- **Palenquero y Creole sanandresano:** falta documentar con fuente el nombre de la comunidad hablante antes de renombrar estos registros.
- **Imágenes de catálogo (pueblos y regiones):** no se cargaron fotografías de comunidades; cada una requiere autorización o licencia verificable. La identidad visual usa fotografías de paisaje y objetos con licencia libre de Wikimedia Commons, listadas con autor, licencia y fuente en `src/main/resources/static/img/CREDITOS.md` y en la sección «Créditos de imágenes» de la portada. No se usan retratos de personas.

### Respaldo de la base de datos

`GET /api/super/respaldos/catalogo` (panel de Alexis → Respaldos) exporta en JSON y en modo solo lectura el catálogo y el diccionario. El respaldo completo de MySQL se hace en el servidor:

```powershell
mysqldump -u root -p --default-character-set=utf8mb4 diccionario_lengua_materna > respaldo.sql
```

La restauración no se ofrece desde la web porque es una operación destructiva.

**Comprobar un respaldo sin tocar la base original.** Se restaura siempre en una base de prueba con otro nombre, nunca sobre `diccionario_lengua_materna`:

```powershell
# 1. El archivo debe terminar con "-- Dump completed"
Get-Content respaldo.sql -Tail 2
# 2. Crear una base de prueba vacía e importar el respaldo en ella
mysql -u root -p -e "CREATE DATABASE diccionario_restauracion_prueba CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
cmd /c "mysql -u root -p --default-character-set=utf8mb4 diccionario_restauracion_prueba < respaldo.sql"
# 3. Revisar tablas y filas (table_rows es aproximado en InnoDB; para cifras exactas usar SELECT COUNT(*))
mysql -u root -p -e "SELECT table_name, table_rows FROM information_schema.tables WHERE table_schema='diccionario_restauracion_prueba'"
```

Para probar la aplicación sobre esa copia, arrancar el backend con `DB_URL=jdbc:mysql://localhost:3306/diccionario_restauracion_prueba?...`. La base de prueba se elimina después manualmente, con cuidado de no confundir el nombre.

## 14. Estructura principal

```text
DICCIONARIO-LENGUA-MATERNA-/
├── src/main/java/com/diccionario/lenguamaterna/   Backend (Spring Boot)
│   ├── config/      seguridad, recursos estáticos y manejo de errores
│   ├── controller/  API REST
│   ├── dto/         objetos de entrada y salida
│   ├── entity/      entidades JPA
│   ├── repository/  acceso a datos
│   ├── security/    JWT y RolActual (rol de la sesión)
│   └── service/     lógica de negocio e inicializadores de catálogos
├── src/main/resources/
│   ├── application*.properties   configuración (MySQL, perfil local H2)
│   └── static/                   Frontend: index (portada), panel, diccionario,
│                                 login, registro, perfil, admin, usuarios, css/, js/,
│                                 img/ (logotipo y fotografías con CREDITOS.md)
├── src/test/                     Pruebas unitarias y de integración (H2 en memoria)
├── microservicio-reportes/       Microservicio independiente de fichas PDF
├── database/                     schema.sql, vistas, procedimientos, funciones y triggers MySQL
├── docs/diagramas/               Diagramas PlantUML
├── uploads/                      Audios e imágenes cargados (no se versiona)
├── data/                         Base H2 del perfil local (no se versiona)
├── .github/workflows/            Integración continua (pruebas Maven)
├── pom.xml, mvnw, mvnw.cmd, .mvn/ Maven Wrapper
├── README.md                     Esta guía
└── LEEME_PRIMERO.txt             Inicio rápido
```

Los respaldos y diagnósticos generados durante el desarrollo no forman parte del repositorio: se conservan fuera de él y `.gitignore` impide que vuelvan a versionarse.
