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
 * ARCHIVO: CommandExecutor.java
 * DESCRIPCIÓN: Clase que contiene la lógica de ejecución de los 6
 *              comandos soportados por el servidor. Cada método
 *              corresponde a una funcionalidad: abrir/cerrar apps,
 *              listar procesos, mostrar alertas, capturar pantalla
 *              y obtener información del sistema operativo.
 * ====================================================================
 */
package server;

// Importaciones para ejecución de procesos del sistema operativo
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;

// Importaciones para captura de pantalla
import java.awt.Robot;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.AWTException;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

// Importaciones para codificación Base64 de la imagen
import java.io.ByteArrayOutputStream;
import java.util.Base64;

// Importaciones para mostrar alertas en la máquina remota
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

// Importaciones para información del sistema
import java.net.InetAddress;

// Importación del protocolo compartido
import common.Protocol;

/**
 * CommandExecutor - Ejecutor de comandos remotos.
 * 
 * Esta clase encapsula toda la lógica para ejecutar las 6 funcionalidades
 * del servidor. Cada método recibe los parámetros necesarios y retorna
 * una cadena de respuesta formateada según el protocolo definido.
 */
public class CommandExecutor {

    // =====================================================================
    // 1. ABRIR APLICACIÓN
    // =====================================================================

    /**
     * Abre una aplicación en la máquina donde se ejecuta el servidor.
     * Usa Runtime.exec() para lanzar el proceso del sistema operativo.
     * 
     * Ejemplos de rutas válidas:
     *   - "notepad.exe"     → Abre el Bloc de notas
     *   - "calc.exe"        → Abre la Calculadora
     *   - "mspaint.exe"     → Abre Paint
     *   - "C:\\ruta\\app.exe" → Abre una aplicación por ruta completa
     * 
     * @param appPath Ruta o nombre del ejecutable a abrir
     * @return Respuesta formateada indicando éxito o error
     */
    public static String openApp(String appPath) {
        try {
            // Ejecutar el comando del sistema para abrir la aplicación
            // Se usa cmd /c para soportar tanto nombres simples como rutas completas
            Runtime.getRuntime().exec(new String[]{"cmd", "/c", "start", "", appPath});

            // Registrar en consola del servidor qué aplicación se abrió
            System.out.println("  [EJECUTADO] Aplicación abierta: " + appPath);

            // Retornar respuesta exitosa al cliente
            return Protocol.buildOkResponse("Aplicación abierta exitosamente: " + appPath);

        } catch (IOException e) {
            // Si falla (ruta inválida, permisos, etc.), retornar error
            System.out.println("  [ERROR] No se pudo abrir: " + appPath + " - " + e.getMessage());
            return Protocol.buildErrorResponse("No se pudo abrir la aplicación: " + e.getMessage());
        }
    }

    // =====================================================================
    // 2. CERRAR APLICACIÓN (MATAR PROCESO)
    // =====================================================================

    /**
     * Cierra/mata un proceso en la máquina remota usando el comando
     * 'taskkill' de Windows. El flag /F fuerza el cierre del proceso.
     * 
     * Ejemplos de nombres de proceso:
     *   - "notepad.exe"
     *   - "chrome.exe"
     *   - "mspaint.exe"
     * 
     * @param processName Nombre del proceso a cerrar (incluyendo .exe)
     * @return Respuesta formateada indicando éxito o error
     */
    public static String killProcess(String processName) {
        try {
            // Construir y ejecutar el comando taskkill de Windows
            // /IM = Image Name (nombre del proceso)
            // /F  = Force (forzar cierre sin preguntar)
            Process process = Runtime.getRuntime().exec(new String[]{"taskkill", "/IM", processName, "/F"});

            // Leer la salida del comando para verificar el resultado
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append(" ");
            }
            reader.close();

            // Leer también la salida de error (por si el proceso no existe)
            BufferedReader errorReader = new BufferedReader(
                new InputStreamReader(process.getErrorStream())
            );
            StringBuilder errorOutput = new StringBuilder();
            while ((line = errorReader.readLine()) != null) {
                errorOutput.append(line).append(" ");
            }
            errorReader.close();

            // Esperar a que el comando termine y obtener el código de salida
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                // Código 0 = éxito
                System.out.println("  [EJECUTADO] Proceso terminado: " + processName);
                return Protocol.buildOkResponse("Proceso terminado: " + processName);
            } else {
                // Código != 0 = el proceso no se encontró o hubo un error
                System.out.println("  [ERROR] No se pudo cerrar: " + processName);
                String errorMsg = errorOutput.length() > 0 ? errorOutput.toString().trim() : "Proceso no encontrado";
                return Protocol.buildErrorResponse("No se pudo cerrar el proceso: " + errorMsg);
            }

        } catch (IOException | InterruptedException e) {
            System.out.println("  [ERROR] Excepción al cerrar proceso: " + e.getMessage());
            return Protocol.buildErrorResponse("Error al cerrar proceso: " + e.getMessage());
        }
    }

    // =====================================================================
    // 3. LISTAR PROCESOS ACTIVOS
    // =====================================================================

    /**
     * Obtiene la lista de todos los procesos activos en la máquina remota
     * usando el comando 'tasklist' de Windows.
     * 
     * La salida incluye: nombre del proceso, PID, tipo de sesión,
     * número de sesión y uso de memoria.
     * 
     * @return Respuesta con la lista de procesos formateada
     */
    public static String listProcesses() {
        try {
            // Ejecutar el comando tasklist de Windows
            Process process = Runtime.getRuntime().exec(new String[]{"tasklist"});

            // Leer toda la salida del comando línea por línea
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream())
            );
            StringBuilder output = new StringBuilder();
            String line;
            int lineCount = 0;

            while ((line = reader.readLine()) != null) {
                // Usamos un delimitador especial '|' en lugar de '\n' para enviar todo en una sola línea TCP
                output.append(line).append("|");
                lineCount++;
            }
            reader.close();

            // Esperar a que termine el comando
            process.waitFor();

            System.out.println("  [EJECUTADO] Lista de procesos obtenida (" + lineCount + " líneas)");

            // Retornar la lista completa como respuesta
            return Protocol.buildOkResponse(output.toString().trim());

        } catch (IOException | InterruptedException e) {
            System.out.println("  [ERROR] No se pudo listar procesos: " + e.getMessage());
            return Protocol.buildErrorResponse("Error al listar procesos: " + e.getMessage());
        }
    }

    // =====================================================================
    // 4. MOSTRAR ALERTA EN LA MÁQUINA REMOTA
    // =====================================================================

    /**
     * Muestra un cuadro de diálogo (JOptionPane) con un mensaje en la
     * máquina donde se ejecuta el servidor. El diálogo se ejecuta en
     * un hilo separado para no bloquear el servidor mientras el usuario
     * remoto no cierre la ventana.
     * 
     * @param message Mensaje a mostrar en la alerta
     * @return Respuesta confirmando que la alerta fue mostrada
     */
    public static String showAlert(String message) {
        try {
            // Ejecutar la alerta en el hilo de Swing (EDT) para seguridad de hilos
            // Usamos invokeLater para no bloquear el servidor esperando que
            // el usuario cierre el diálogo
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    // Mostrar el diálogo de información con el mensaje recibido
                    JOptionPane.showMessageDialog(
                        null,                          // Sin ventana padre
                        message,                       // Mensaje a mostrar
                        "Mensaje Remoto",              // Título de la ventana
                        JOptionPane.INFORMATION_MESSAGE // Tipo: información
                    );
                }
            });

            System.out.println("  [EJECUTADO] Alerta mostrada: " + message);
            return Protocol.buildOkResponse("Alerta mostrada en la máquina remota");

        } catch (Exception e) {
            System.out.println("  [ERROR] No se pudo mostrar alerta: " + e.getMessage());
            return Protocol.buildErrorResponse("Error al mostrar alerta: " + e.getMessage());
        }
    }

    // =====================================================================
    // 5. CAPTURA DE PANTALLA
    // =====================================================================

    /**
     * Toma una captura de pantalla completa de la máquina remota usando
     * java.awt.Robot. La imagen se convierte a formato PNG y se codifica
     * en Base64 para poder enviarla como texto a través del socket TCP.
     * 
     * El cliente decodificará el Base64 para reconstruir la imagen.
     * 
     * @return Respuesta con la imagen codificada en Base64, o error
     */
    public static String takeScreenshot() {
        try {
            // Crear un objeto Robot para interactuar con la pantalla
            Robot robot = new Robot();

            // Obtener las dimensiones de la pantalla completa
            Rectangle screenRect = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());

            // Capturar la pantalla completa como BufferedImage
            BufferedImage screenshot = robot.createScreenCapture(screenRect);

            // Convertir la imagen a bytes en formato PNG
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(screenshot, "png", baos);
            byte[] imageBytes = baos.toByteArray();
            baos.close();

            // Codificar los bytes de la imagen en Base64 (texto seguro para TCP)
            String base64Image = Base64.getEncoder().encodeToString(imageBytes);

            System.out.println("  [EJECUTADO] Captura de pantalla tomada (" + imageBytes.length + " bytes)");

            // Retornar con el prefijo especial IMG: para que el cliente
            // sepa que es una imagen y no texto normal
            return Protocol.buildOkResponse(Protocol.RESP_IMG_PREFIX + base64Image);

        } catch (AWTException e) {
            System.out.println("  [ERROR] Error de Robot al capturar pantalla: " + e.getMessage());
            return Protocol.buildErrorResponse("Error al capturar pantalla: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("  [ERROR] Error de I/O al procesar imagen: " + e.getMessage());
            return Protocol.buildErrorResponse("Error al procesar la imagen: " + e.getMessage());
        }
    }

    // =====================================================================
    // 6. INFORMACIÓN DEL SISTEMA
    // =====================================================================

    /**
     * Recopila información del sistema operativo de la máquina remota.
     * Incluye: nombre del OS, versión, arquitectura, nombre de usuario,
     * directorio de usuario, nombre del equipo, IP, procesadores
     * disponibles y memoria de la JVM.
     * 
     * @return Respuesta con la información del sistema formateada
     */
    public static String getSystemInfo() {
        try {
            // Construir la información del sistema usando System.getProperty()
            StringBuilder info = new StringBuilder();

            // Información del sistema operativo
            info.append("=== INFORMACIÓN DEL SISTEMA REMOTO ===|");
            info.append("Sistema Operativo: ").append(System.getProperty("os.name")).append("|");
            info.append("Versión del OS: ").append(System.getProperty("os.version")).append("|");
            info.append("Arquitectura: ").append(System.getProperty("os.arch")).append("|");

            // Información del usuario
            info.append("Usuario: ").append(System.getProperty("user.name")).append("|");
            info.append("Directorio del usuario: ").append(System.getProperty("user.home")).append("|");

            // Información de red
            info.append("Nombre del equipo: ").append(InetAddress.getLocalHost().getHostName()).append("|");
            info.append("Dirección IP: ").append(InetAddress.getLocalHost().getHostAddress()).append("|");

            // Información de hardware/JVM
            Runtime runtime = Runtime.getRuntime();
            info.append("Procesadores disponibles: ").append(runtime.availableProcessors()).append("|");

            // Convertir bytes a megabytes para mejor legibilidad
            long totalMemoryMB = runtime.totalMemory() / (1024 * 1024);
            long freeMemoryMB = runtime.freeMemory() / (1024 * 1024);
            long maxMemoryMB = runtime.maxMemory() / (1024 * 1024);

            info.append("Memoria JVM total: ").append(totalMemoryMB).append(" MB|");
            info.append("Memoria JVM libre: ").append(freeMemoryMB).append(" MB|");
            info.append("Memoria JVM máxima: ").append(maxMemoryMB).append(" MB|");

            // Información de Java
            info.append("Versión de Java: ").append(System.getProperty("java.version")).append("|");
            info.append("======================================");

            System.out.println("  [EJECUTADO] Información del sistema obtenida");

            return Protocol.buildOkResponse(info.toString());

        } catch (Exception e) {
            System.out.println("  [ERROR] No se pudo obtener info del sistema: " + e.getMessage());
            return Protocol.buildErrorResponse("Error al obtener información del sistema: " + e.getMessage());
        }
    }
}
