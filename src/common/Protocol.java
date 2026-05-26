/*
 * ====================================================================
 * PROYECTO FINAL - UNIDAD III: PROGRAMACIÓN CON SOCKETS TCP
 * ====================================================================
 * 
 * DESCRIPCIÓN GENERAL:
 * Aplicación de control remoto por red local utilizando sockets TCP.
 * Permite al operador (cliente) enviar comandos a una máquina remota
 * (servidor) para: abrir/cerrar aplicaciones, listar procesos,
 * mostrar alertas, tomar capturas de pantalla y obtener información
 * del sistema.
 * 
 * REQUISITOS PARA SU FUNCIONAMIENTO:
 * 1. Ambas máquinas deben estar en la MISMA red local (LAN/WiFi)
 * 2. Java JDK 8 o superior instalado en ambas máquinas
 * 3. El puerto 9090 debe estar libre y no bloqueado por firewall
 * 4. Ejecutar primero el SERVIDOR en la máquina a controlar
 * 5. Luego ejecutar el CLIENTE e ingresar la IP del servidor
 * 
 * ARCHIVO: Protocol.java
 * DESCRIPCIÓN: Clase utilitaria que define las constantes del protocolo
 *              de comunicación TCP compartido entre cliente y servidor.
 *              Incluye los nombres de los comandos, formato de mensajes
 *              y métodos auxiliares para construir y parsear mensajes.
 * ====================================================================
 */
package common;

/**
 * Clase Protocol - Define el protocolo de comunicación entre cliente y servidor.
 * 
 * Formato de mensajes:
 *   Comando:   ACCION:ARGUMENTO
 *   Respuesta: OK:datos  ó  ERROR:mensaje
 * 
 * Para la captura de pantalla, la imagen se codifica en Base64:
 *   Respuesta: OK:IMG:base64_data
 */
public class Protocol {

    // =====================================================================
    // CONFIGURACIÓN DE RED
    // =====================================================================

    /** Puerto TCP por defecto donde el servidor escucha conexiones */
    public static final int DEFAULT_PORT = 9090;

    // =====================================================================
    // CONSTANTES DE COMANDOS (enviados por el cliente)
    // =====================================================================

    /** Comando para abrir una aplicación. Formato: OPEN:ruta_del_programa */
    public static final String CMD_OPEN = "OPEN";

    /** Comando para cerrar/matar un proceso. Formato: KILL:nombre_proceso */
    public static final String CMD_KILL = "KILL";

    /** Comando para listar todos los procesos activos. Sin argumentos. */
    public static final String CMD_LIST_PROCS = "LIST_PROCS";

    /** Comando para mostrar una alerta en la máquina remota. Formato: ALERT:mensaje */
    public static final String CMD_ALERT = "ALERT";

    /** Comando para tomar una captura de pantalla. Sin argumentos. */
    public static final String CMD_SCREENSHOT = "SCREENSHOT";

    /** Comando para obtener información del sistema remoto. Sin argumentos. */
    public static final String CMD_SYS_INFO = "SYS_INFO";

    // =====================================================================
    // CONSTANTES DE RESPUESTA (enviadas por el servidor)
    // =====================================================================

    /** Prefijo de respuesta exitosa */
    public static final String RESP_OK = "OK";

    /** Prefijo de respuesta con error */
    public static final String RESP_ERROR = "ERROR";

    /** Prefijo especial para datos de imagen en Base64 */
    public static final String RESP_IMG_PREFIX = "IMG:";

    // =====================================================================
    // SEPARADOR
    // =====================================================================

    /** Separador entre la acción y el argumento del comando */
    public static final String SEPARATOR = ":";

    // =====================================================================
    // MÉTODOS UTILITARIOS
    // =====================================================================

    /**
     * Construye un mensaje de comando con argumento.
     * Ejemplo: buildCommand("OPEN", "notepad.exe") → "OPEN:notepad.exe"
     * 
     * @param command Nombre del comando (usar constantes CMD_*)
     * @param argument Argumento del comando
     * @return Mensaje formateado listo para enviar
     */
    public static String buildCommand(String command, String argument) {
        return command + SEPARATOR + argument;
    }

    /**
     * Construye un mensaje de comando sin argumento.
     * Ejemplo: buildCommand("LIST_PROCS") → "LIST_PROCS"
     * 
     * @param command Nombre del comando (usar constantes CMD_*)
     * @return Mensaje formateado listo para enviar
     */
    public static String buildCommand(String command) {
        return command;
    }

    /**
     * Construye una respuesta exitosa.
     * Ejemplo: buildOkResponse("Aplicación abierta") → "OK:Aplicación abierta"
     * 
     * @param data Datos o mensaje de la respuesta
     * @return Respuesta formateada
     */
    public static String buildOkResponse(String data) {
        return RESP_OK + SEPARATOR + data;
    }

    /**
     * Construye una respuesta de error.
     * Ejemplo: buildErrorResponse("Proceso no encontrado") → "ERROR:Proceso no encontrado"
     * 
     * @param message Mensaje de error
     * @return Respuesta de error formateada
     */
    public static String buildErrorResponse(String message) {
        return RESP_ERROR + SEPARATOR + message;
    }

    /**
     * Extrae el nombre del comando de un mensaje recibido.
     * Ejemplo: parseCommand("OPEN:notepad.exe") → "OPEN"
     * Ejemplo: parseCommand("LIST_PROCS") → "LIST_PROCS"
     * 
     * @param message Mensaje completo recibido
     * @return Nombre del comando extraído
     */
    public static String parseCommand(String message) {
        // Si el mensaje contiene un separador, extraer solo la parte del comando
        if (message.contains(SEPARATOR)) {
            return message.substring(0, message.indexOf(SEPARATOR)).trim();
        }
        // Si no tiene separador, el mensaje completo es el comando
        return message.trim();
    }

    /**
     * Extrae el argumento de un mensaje de comando.
     * Ejemplo: parseArgument("OPEN:notepad.exe") → "notepad.exe"
     * Ejemplo: parseArgument("LIST_PROCS") → "" (sin argumento)
     * 
     * @param message Mensaje completo recibido
     * @return Argumento extraído, o cadena vacía si no tiene
     */
    public static String parseArgument(String message) {
        // Si contiene separador, extraer todo después del primer separador
        if (message.contains(SEPARATOR)) {
            return message.substring(message.indexOf(SEPARATOR) + 1).trim();
        }
        // Sin separador = sin argumento
        return "";
    }
}
