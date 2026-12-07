package com.diccionario.lenguamaterna.entity;

/**
 * Valores controlados del modulo "Auditoria y registros". Se guardan como
 * texto (EnumType.STRING) y cada uno lleva su etiqueta en espanol para la
 * interfaz, de modo que el frontend no invente nombres.
 */
public final class AuditoriaCatalogo {

    private AuditoriaCatalogo() {
    }

    /** Identifica si el registro lo genero el sistema o lo escribio una persona. */
    public enum Origen {
        AUTOMATICO("Automático"),
        MANUAL("Registro manual");

        private final String etiqueta;
        Origen(String etiqueta) { this.etiqueta = etiqueta; }
        public String etiqueta() { return etiqueta; }
    }

    public enum Resultado {
        EXITOSO("Exitoso"),
        FALLIDO("Fallido");

        private final String etiqueta;
        Resultado(String etiqueta) { this.etiqueta = etiqueta; }
        public String etiqueta() { return etiqueta; }
    }

    public enum TipoAccion {
        INICIO_SESION("Inicio de sesión"),
        CIERRE_SESION("Cierre de sesión"),
        CREACION("Creación"),
        MODIFICACION("Modificación"),
        ELIMINACION("Eliminación"),
        ENVIO_REVISION("Envío a revisión"),
        REVISION("Revisión de contenido"),
        APROBACION("Aprobación"),
        RECHAZO("Rechazo"),
        CAMBIO_ROL("Cambio de rol"),
        CAMBIO_ESTADO_CUENTA("Activación o desactivación de cuenta"),
        CAMBIO_CONTRASENA("Cambio de contraseña"),
        CARGA_ARCHIVO("Carga de archivo"),
        EXPORTACION("Exportación de datos"),
        ACCESO_DENEGADO("Acceso denegado"),
        REGISTRO_MANUAL("Registro manual");

        private final String etiqueta;
        TipoAccion(String etiqueta) { this.etiqueta = etiqueta; }
        public String etiqueta() { return etiqueta; }
    }

    public enum Modulo {
        AUTENTICACION("Autenticación"),
        USUARIOS("Usuarios y cuentas"),
        PERFIL("Perfil personal"),
        PALABRAS("Palabras"),
        TRADUCCIONES("Traducciones"),
        LENGUAS("Lenguas"),
        TERRITORIOS("Pueblos y territorios"),
        FLUJO_EDITORIAL("Flujo editorial"),
        SUGERENCIAS("Sugerencias"),
        AUDIOS("Audios"),
        IMAGENES("Imágenes"),
        AUDITORIA("Auditoría"),
        REPORTES("Reportes"),
        RESPALDOS("Respaldos"),
        CONFIGURACION("Configuración del sistema"),
        GENERAL("General");

        private final String etiqueta;
        Modulo(String etiqueta) { this.etiqueta = etiqueta; }
        public String etiqueta() { return etiqueta; }
    }

    /** Categorias disponibles para los registros manuales. */
    public enum CategoriaManual {
        INCIDENCIA("Incidencia"),
        MANTENIMIENTO("Mantenimiento"),
        REVISION_ADMINISTRATIVA("Revisión administrativa"),
        CAPACITACION("Capacitación o reunión"),
        OBSERVACION("Observación"),
        OTRO("Otro");

        private final String etiqueta;
        CategoriaManual(String etiqueta) { this.etiqueta = etiqueta; }
        public String etiqueta() { return etiqueta; }
    }
}
