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
 * ARCHIVO: RemoteControlServer.java
 * DESCRIPCIÓN: Clase principal del servidor TCP. Crea un ServerSocket
 *              en el puerto 9090 y escucha conexiones entrantes.
 *              Cada conexión se maneja en un hilo separado mediante
 *              ClientHandler, permitiendo múltiples clientes.
 * ====================================================================
 */
package server;

// Importaciones para el servidor de sockets TCP
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetAddress;

// Importación del protocolo compartido
import common.Protocol;

/**
 * RemoteControlServer - Punto de entrada del servidor de control remoto.
 * 
 * Este programa debe ejecutarse en la MÁQUINA QUE SERÁ CONTROLADA.
 * Una vez iniciado, el servidor queda a la espera de conexiones
 * de clientes en el puerto definido (9090 por defecto).
 * 
 * Uso:
 *   java server.RemoteControlServer
 *   java server.RemoteControlServer [puerto]   (puerto opcional)
 */
public class RemoteControlServer {

    /**
     * Método principal - Inicia el servidor TCP.
     * 
     * @param args Argumentos de línea de comandos.
     *             args[0] (opcional): Puerto TCP a usar (default: 9090)
     */
    public static void main(String[] args) {

        // Determinar el puerto a usar (del argumento o el default)
        int port = Protocol.DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Puerto inválido: " + args[0] + ". Usando puerto por defecto: " + Protocol.DEFAULT_PORT);
            }
        }

        // Variable del ServerSocket declarada fuera del try para el finally
        ServerSocket serverSocket = null;

        try {
            // ============================================================
            // CREAR EL SERVIDOR TCP
            // ============================================================
            // ServerSocket escucha en el puerto especificado por conexiones
            serverSocket = new ServerSocket(port);

            // Obtener la IP local para mostrarla al usuario
            String localIP = InetAddress.getLocalHost().getHostAddress();

            // ============================================================
            // MOSTRAR INFORMACIÓN DE INICIO
            // ============================================================
            System.out.println("====================================================");
            System.out.println("   SERVIDOR DE CONTROL REMOTO - SOCKETS TCP");
            System.out.println("====================================================");
            System.out.println("  Estado:    ACTIVO");
            System.out.println("  IP Local:  " + localIP);
            System.out.println("  Puerto:    " + port);
            System.out.println("====================================================");
            System.out.println("  Esperando conexiones de clientes...");
            System.out.println("  (Presiona Ctrl+C para detener el servidor)");
            System.out.println("====================================================");
            System.out.println();

            // ============================================================
            // BUCLE PRINCIPAL: Aceptar conexiones indefinidamente
            // ============================================================
            while (true) {
                // accept() BLOQUEA la ejecución hasta que un cliente se conecte
                // Cuando un cliente se conecta, retorna un nuevo Socket
                Socket clientSocket = serverSocket.accept();

                // Mostrar información del nuevo cliente
                String clientIP = clientSocket.getInetAddress().getHostAddress();
                System.out.println("[NUEVA CONEXIÓN] Cliente: " + clientIP);

                // Crear un nuevo hilo para manejar este cliente
                // Esto permite que el servidor siga aceptando más conexiones
                ClientHandler handler = new ClientHandler(clientSocket);
                Thread clientThread = new Thread(handler);

                // Marcar como daemon para que no impida el cierre del servidor
                clientThread.setDaemon(true);

                // Iniciar el hilo del manejador de cliente
                clientThread.start();
            }

        } catch (IOException e) {
            System.out.println("[ERROR FATAL] No se pudo iniciar el servidor: " + e.getMessage());
            System.out.println("  Posibles causas:");
            System.out.println("  - El puerto " + port + " ya está en uso por otro programa");
            System.out.println("  - No tiene permisos para abrir el puerto");
            System.out.println("  - El firewall está bloqueando el puerto");

        } finally {
            // Cerrar el ServerSocket al terminar
            if (serverSocket != null && !serverSocket.isClosed()) {
                try {
                    serverSocket.close();
                    System.out.println("[SERVIDOR] ServerSocket cerrado.");
                } catch (IOException e) {
                    System.out.println("[ERROR] Error al cerrar el ServerSocket: " + e.getMessage());
                }
            }
        }
    }
}
