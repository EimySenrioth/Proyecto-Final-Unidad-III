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
 * ARCHIVO: ClientHandler.java
 * DESCRIPCIÓN: Hilo (Runnable) que maneja la comunicación con un
 *              cliente conectado. Lee los comandos enviados por el
 *              cliente, los interpreta usando el protocolo definido,
 *              delega la ejecución a CommandExecutor y envía la
 *              respuesta de vuelta al cliente.
 * ====================================================================
 */
package server;

// Importaciones para comunicación por sockets
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.IOException;
import java.net.Socket;

// Importación del protocolo compartido
import common.Protocol;

/**
 * ClientHandler - Maneja la sesión de un cliente conectado.
 * 
 * Implementa Runnable para ejecutarse en un hilo separado, permitiendo
 * que el servidor atienda múltiples clientes simultáneamente.
 * 
 * Flujo de trabajo:
 * 1. Recibe el socket del cliente conectado
 * 2. Abre streams de entrada/salida
 * 3. Lee comandos en un bucle continuo
 * 4. Parsea cada comando y lo delega a CommandExecutor
 * 5. Envía la respuesta al cliente
 * 6. Repite hasta que el cliente se desconecte
 */
public class ClientHandler implements Runnable {

    /** Socket de la conexión con el cliente */
    private Socket clientSocket;

    /** Dirección IP del cliente para los logs */
    private String clientAddress;

    /**
     * Constructor que recibe el socket del cliente aceptado.
     * 
     * @param socket Socket de la conexión establecida con el cliente
     */
    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
        // Obtener la IP del cliente para mostrar en los logs del servidor
        this.clientAddress = socket.getInetAddress().getHostAddress();
    }

    /**
     * Método principal del hilo. Se ejecuta cuando el hilo inicia.
     * Maneja toda la comunicación con el cliente en un bucle.
     */
    @Override
    public void run() {
        System.out.println("[CONEXIÓN] Cliente conectado desde: " + clientAddress);

        // Declarar los streams fuera del try para poder cerrarlos en finally
        BufferedReader input = null;
        PrintWriter output = null;

        try {
            // Crear el lector de entrada (recibe comandos del cliente)
            // BufferedReader lee texto línea por línea del InputStream del socket
            input = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream())
            );

            // Crear el escritor de salida (envía respuestas al cliente)
            // PrintWriter con autoFlush=true envía los datos inmediatamente
            output = new PrintWriter(clientSocket.getOutputStream(), true);

            // Enviar mensaje de bienvenida al cliente
            output.println(Protocol.buildOkResponse("Conexión establecida con el servidor de control remoto"));

            // Variable para almacenar cada línea/comando recibido
            String commandLine;

            // ============================================================
            // BUCLE PRINCIPAL: leer y procesar comandos hasta desconexión
            // ============================================================
            while ((commandLine = input.readLine()) != null) {

                // Ignorar líneas vacías
                if (commandLine.trim().isEmpty()) {
                    continue;
                }

                // Mostrar el comando recibido en la consola del servidor
                System.out.println("[COMANDO] De " + clientAddress + ": " + commandLine);

                // Parsear el comando y su argumento usando el protocolo
                String command = Protocol.parseCommand(commandLine);
                String argument = Protocol.parseArgument(commandLine);

                // Variable para almacenar la respuesta
                String response;

                // ========================================================
                // SWITCH: Ejecutar la acción correspondiente al comando
                // ========================================================
                switch (command) {

                    case Protocol.CMD_OPEN:
                        // Abrir una aplicación en la máquina remota
                        if (argument.isEmpty()) {
                            response = Protocol.buildErrorResponse("Debe especificar la ruta de la aplicación");
                        } else {
                            response = CommandExecutor.openApp(argument);
                        }
                        break;

                    case Protocol.CMD_KILL:
                        // Cerrar/matar un proceso por nombre
                        if (argument.isEmpty()) {
                            response = Protocol.buildErrorResponse("Debe especificar el nombre del proceso");
                        } else {
                            response = CommandExecutor.killProcess(argument);
                        }
                        break;

                    case Protocol.CMD_LIST_PROCS:
                        // Listar todos los procesos activos
                        response = CommandExecutor.listProcesses();
                        break;

                    case Protocol.CMD_ALERT:
                        // Mostrar alerta con mensaje en la máquina remota
                        if (argument.isEmpty()) {
                            response = Protocol.buildErrorResponse("Debe especificar el mensaje de la alerta");
                        } else {
                            response = CommandExecutor.showAlert(argument);
                        }
                        break;

                    case Protocol.CMD_SCREENSHOT:
                        // Tomar captura de pantalla y enviarla codificada
                        response = CommandExecutor.takeScreenshot();
                        break;

                    case Protocol.CMD_SYS_INFO:
                        // Obtener información del sistema remoto
                        response = CommandExecutor.getSystemInfo();
                        break;

                    default:
                        // Comando no reconocido
                        System.out.println("  [ADVERTENCIA] Comando desconocido: " + command);
                        response = Protocol.buildErrorResponse("Comando no reconocido: " + command);
                        break;
                }

                // Enviar la respuesta al cliente
                output.println(response);
                System.out.println("[RESPUESTA] Enviada a " + clientAddress + " (" + response.length() + " caracteres)");
            }

        } catch (IOException e) {
            // Error de comunicación (el cliente se desconectó abruptamente, etc.)
            System.out.println("[ERROR] Error de comunicación con " + clientAddress + ": " + e.getMessage());

        } finally {
            // ============================================================
            // LIMPIEZA: Cerrar todos los recursos al finalizar
            // ============================================================
            try {
                if (input != null) input.close();
                if (output != null) output.close();
                if (clientSocket != null && !clientSocket.isClosed()) {
                    clientSocket.close();
                }
            } catch (IOException e) {
                System.out.println("[ERROR] Error al cerrar conexión: " + e.getMessage());
            }

            System.out.println("[DESCONEXIÓN] Cliente desconectado: " + clientAddress);
        }
    }
}
