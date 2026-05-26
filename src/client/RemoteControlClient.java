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
 * ARCHIVO: RemoteControlClient.java
 * DESCRIPCIÓN: Cliente TCP con interfaz gráfica (Swing). Proporciona
 *              una GUI con botones para cada una de las 6 funcionalidades,
 *              un campo para ingresar la IP del servidor, un área de
 *              log para ver los resultados y una barra de estado.
 * ====================================================================
 */
package client;

// Importaciones de Swing para la interfaz gráfica
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JOptionPane;
import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.SwingUtilities;
import javax.swing.border.TitledBorder;
import javax.swing.border.EmptyBorder;

// Importaciones de AWT para layout y estilos
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.Cursor;

// Importaciones para eventos de botones
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

// Importaciones para comunicación por sockets
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.IOException;
import java.net.Socket;

// Importación del protocolo compartido
import common.Protocol;

// Importación para formatear la hora en el log
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * RemoteControlClient - Cliente de control remoto con GUI.
 * 
 * Interfaz gráfica que permite al usuario:
 * 1. Conectarse a un servidor remoto por IP
 * 2. Enviar los 6 comandos mediante botones
 * 3. Ver las respuestas en un área de log
 * 4. Visualizar capturas de pantalla remotas
 */
public class RemoteControlClient extends JFrame {

    // =====================================================================
    // COMPONENTES DE RED
    // =====================================================================

    /** Socket TCP para la conexión con el servidor */
    private Socket socket;

    /** Escritor para enviar comandos al servidor */
    private PrintWriter output;

    /** Lector para recibir respuestas del servidor */
    private BufferedReader input;

    /** Indica si el cliente está conectado al servidor */
    private boolean connected = false;

    // =====================================================================
    // COMPONENTES DE LA GUI
    // =====================================================================

    /** Campo de texto para ingresar la IP del servidor */
    private JTextField ipField;

    /** Campo de texto para ingresar el puerto */
    private JTextField portField;

    /** Botón para conectar/desconectar del servidor */
    private JButton connectButton;

    /** Área de texto para mostrar el historial de comandos y respuestas */
    private JTextArea logArea;

    /** Label de estado (conectado/desconectado) en la parte inferior */
    private JLabel statusLabel;

    /** Array de botones de comandos para habilitar/deshabilitar */
    private JButton[] commandButtons;

    /** Formato de hora para el log */
    private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    /**
     * Constructor - Inicializa y configura toda la interfaz gráfica.
     */
    public RemoteControlClient() {
        // ============================================================
        // CONFIGURACIÓN DE LA VENTANA PRINCIPAL
        // ============================================================
        setTitle("Control Remoto - Cliente TCP");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(750, 600);
        setMinimumSize(new Dimension(650, 500));
        setLocationRelativeTo(null); // Centrar en pantalla
        setLayout(new BorderLayout(10, 10));

        // Manejar el cierre de ventana para desconectar limpiamente
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
                dispose();
                System.exit(0);
            }
        });

        // ============================================================
        // PANEL SUPERIOR: Conexión al servidor
        // ============================================================
        JPanel connectionPanel = createConnectionPanel();
        add(connectionPanel, BorderLayout.NORTH);

        // ============================================================
        // PANEL CENTRAL: Botones de comandos + Área de log
        // ============================================================
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBorder(new EmptyBorder(0, 10, 0, 10));

        // Panel izquierdo con los botones de comandos
        JPanel commandPanel = createCommandPanel();
        centerPanel.add(commandPanel, BorderLayout.WEST);

        // Área de log a la derecha
        JPanel logPanel = createLogPanel();
        centerPanel.add(logPanel, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        // ============================================================
        // PANEL INFERIOR: Barra de estado
        // ============================================================
        JPanel statusPanel = createStatusPanel();
        add(statusPanel, BorderLayout.SOUTH);

        // Mensaje de bienvenida en el log
        appendLog("Sistema", "Cliente de control remoto iniciado.");
        appendLog("Sistema", "Ingresa la IP del servidor y presiona 'Conectar'.");
    }

    // =====================================================================
    // CREACIÓN DE PANELES DE LA GUI
    // =====================================================================

    /**
     * Crea el panel superior con los campos de IP, puerto y botón de conexión.
     */
    private JPanel createConnectionPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(),
            " Conexión al Servidor ",
            TitledBorder.LEFT,
            TitledBorder.TOP
        ));

        // Label y campo de IP
        panel.add(new JLabel("IP del Servidor:"));
        ipField = new JTextField("127.0.0.1", 12);
        ipField.setFont(new Font("Consolas", Font.PLAIN, 13));
        panel.add(ipField);

        // Label y campo de Puerto
        panel.add(new JLabel("Puerto:"));
        portField = new JTextField(String.valueOf(Protocol.DEFAULT_PORT), 5);
        portField.setFont(new Font("Consolas", Font.PLAIN, 13));
        panel.add(portField);

        // Botón de conexión
        connectButton = new JButton("Conectar");
        connectButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        connectButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        connectButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!connected) {
                    connect();
                } else {
                    disconnect();
                }
            }
        });
        panel.add(connectButton);

        return panel;
    }

    /**
     * Crea el panel con los 6 botones de comandos.
     * Los botones inician deshabilitados hasta que se conecte al servidor.
     */
    private JPanel createCommandPanel() {
        JPanel panel = new JPanel(new GridLayout(7, 1, 5, 8));
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(),
            " Comandos Remotos ",
            TitledBorder.LEFT,
            TitledBorder.TOP
        ));
        panel.setPreferredSize(new Dimension(220, 0));

        // Array para almacenar los 6 botones y poder habilitarlos/deshabilitarlos
        commandButtons = new JButton[6];

        // ---- Botón 1: Abrir Aplicación ----
        commandButtons[0] = createStyledButton("Abrir Aplicación");
        commandButtons[0].addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Pedir al usuario la ruta de la aplicación
                String app = JOptionPane.showInputDialog(
                    RemoteControlClient.this,
                    "Ingresa el nombre o ruta de la aplicación:\n" +
                    "(Ejemplos: notepad.exe, calc.exe, mspaint.exe)",
                    "Abrir Aplicación Remota",
                    JOptionPane.QUESTION_MESSAGE
                );
                if (app != null && !app.trim().isEmpty()) {
                    sendCommand(Protocol.buildCommand(Protocol.CMD_OPEN, app.trim()));
                }
            }
        });
        panel.add(commandButtons[0]);

        // ---- Botón 2: Cerrar Aplicación ----
        commandButtons[1] = createStyledButton("Cerrar Aplicación");
        commandButtons[1].addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Pedir al usuario el nombre del proceso a cerrar
                String proc = JOptionPane.showInputDialog(
                    RemoteControlClient.this,
                    "Ingresa el nombre del proceso a cerrar:\n" +
                    "(Ejemplos: notepad.exe, chrome.exe, mspaint.exe)",
                    "Cerrar Proceso Remoto",
                    JOptionPane.QUESTION_MESSAGE
                );
                if (proc != null && !proc.trim().isEmpty()) {
                    sendCommand(Protocol.buildCommand(Protocol.CMD_KILL, proc.trim()));
                }
            }
        });
        panel.add(commandButtons[1]);

        // ---- Botón 3: Listar Procesos ----
        commandButtons[2] = createStyledButton("Listar Procesos");
        commandButtons[2].addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendCommand(Protocol.buildCommand(Protocol.CMD_LIST_PROCS));
            }
        });
        panel.add(commandButtons[2]);

        // ---- Botón 4: Mostrar Alerta ----
        commandButtons[3] = createStyledButton("Mostrar Alerta");
        commandButtons[3].addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Pedir al usuario el mensaje de la alerta
                String msg = JOptionPane.showInputDialog(
                    RemoteControlClient.this,
                    "Ingresa el mensaje que se mostrará\nen la máquina remota:",
                    "Enviar Alerta Remota",
                    JOptionPane.QUESTION_MESSAGE
                );
                if (msg != null && !msg.trim().isEmpty()) {
                    sendCommand(Protocol.buildCommand(Protocol.CMD_ALERT, msg.trim()));
                }
            }
        });
        panel.add(commandButtons[3]);

        // ---- Botón 5: Captura de Pantalla ----
        commandButtons[4] = createStyledButton("Captura de Pantalla");
        commandButtons[4].addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                appendLog("Cliente", "Solicitando captura de pantalla...");
                sendCommand(Protocol.buildCommand(Protocol.CMD_SCREENSHOT));
            }
        });
        panel.add(commandButtons[4]);

        // ---- Botón 6: Info del Sistema ----
        commandButtons[5] = createStyledButton("Info del Sistema");
        commandButtons[5].addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendCommand(Protocol.buildCommand(Protocol.CMD_SYS_INFO));
            }
        });
        panel.add(commandButtons[5]);

        // ---- Botón extra: Limpiar Log ----
        JButton clearButton = new JButton("Limpiar Log");
        clearButton.setFont(new Font("SansSerif", Font.PLAIN, 11));
        clearButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        clearButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                logArea.setText("");
                appendLog("Sistema", "Log limpiado.");
            }
        });
        panel.add(clearButton);

        // Deshabilitar todos los botones de comandos al inicio (no conectado)
        setCommandButtonsEnabled(false);

        return panel;
    }

    /**
     * Crea un botón estilizado con fuente y cursor personalizado.
     * 
     * @param text Texto del botón
     * @return JButton configurado
     */
    private JButton createStyledButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(8, 10, 8, 10));
        return button;
    }

    /**
     * Crea el panel del área de log con scroll.
     */
    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(),
            " Log de Actividad ",
            TitledBorder.LEFT,
            TitledBorder.TOP
        ));

        // Área de texto para el log (no editable, con scroll)
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setMargin(new Insets(5, 5, 5, 5));

        // Envolver en JScrollPane para scroll automático
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    /**
     * Crea la barra de estado en la parte inferior.
     */
    private JPanel createStatusPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.setBorder(BorderFactory.createEtchedBorder());

        statusLabel = new JLabel("Estado: Desconectado");
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusLabel.setForeground(Color.RED);
        panel.add(statusLabel);

        return panel;
    }

    // =====================================================================
    // LÓGICA DE CONEXIÓN Y COMUNICACIÓN TCP
    // =====================================================================

    /**
     * Establece la conexión TCP con el servidor remoto.
     * Se ejecuta al presionar el botón "Conectar".
     */
    private void connect() {
        // Obtener la IP y puerto ingresados por el usuario
        String ip = ipField.getText().trim();
        int port;

        // Validar que se ingresó una IP
        if (ip.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Debes ingresar la dirección IP del servidor.",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Validar y parsear el puerto
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Puerto inválido. Debe ser un número entero.",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            appendLog("Sistema", "Conectando a " + ip + ":" + port + "...");

            // Crear el socket TCP y conectar al servidor
            socket = new Socket(ip, port);

            // Crear los streams de entrada y salida
            output = new PrintWriter(socket.getOutputStream(), true);
            input = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // Leer el mensaje de bienvenida del servidor
            String welcomeMsg = input.readLine();
            if (welcomeMsg != null) {
                appendLog("Servidor", welcomeMsg);
            }

            // Actualizar estado a conectado
            connected = true;
            connectButton.setText("Desconectar");
            ipField.setEditable(false);
            portField.setEditable(false);
            setCommandButtonsEnabled(true);

            // Actualizar barra de estado
            statusLabel.setText("Estado: Conectado a " + ip + ":" + port);
            statusLabel.setForeground(new Color(0, 128, 0)); // Verde

            appendLog("Sistema", "¡Conexión establecida exitosamente!");

        } catch (IOException e) {
            appendLog("Error", "No se pudo conectar: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                "No se pudo conectar al servidor.\n" +
                "Verifica que:\n" +
                "1. El servidor esté ejecutándose\n" +
                "2. La IP sea correcta\n" +
                "3. El puerto no esté bloqueado por firewall\n\n" +
                "Error: " + e.getMessage(),
                "Error de Conexión", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Cierra la conexión TCP con el servidor.
     * Se ejecuta al presionar "Desconectar" o cerrar la ventana.
     */
    private void disconnect() {
        try {
            // Cerrar los streams y el socket
            if (input != null) input.close();
            if (output != null) output.close();
            if (socket != null && !socket.isClosed()) socket.close();

        } catch (IOException e) {
            appendLog("Error", "Error al desconectar: " + e.getMessage());
        }

        // Actualizar estado a desconectado
        connected = false;
        connectButton.setText("Conectar");
        ipField.setEditable(true);
        portField.setEditable(true);
        setCommandButtonsEnabled(false);

        // Actualizar barra de estado
        statusLabel.setText("Estado: Desconectado");
        statusLabel.setForeground(Color.RED);

        appendLog("Sistema", "Desconectado del servidor.");
    }

    /**
     * Envía un comando al servidor y procesa la respuesta.
     * Este método se ejecuta al presionar cualquier botón de comando.
     * 
     * @param command Comando formateado según el protocolo
     */
    private void sendCommand(String command) {
        // Verificar que estemos conectados
        if (!connected || output == null || input == null) {
            appendLog("Error", "No hay conexión con el servidor.");
            return;
        }

        try {
            // Mostrar el comando enviado en el log
            appendLog("Cliente", "Enviando: " + command);

            // Enviar el comando al servidor a través del socket
            output.println(command);

            // Leer la respuesta del servidor
            String response = input.readLine();

            if (response == null) {
                // Si la respuesta es null, el servidor se desconectó
                appendLog("Error", "El servidor cerró la conexión.");
                disconnect();
                return;
            }

            // Procesar la respuesta según su tipo
            processResponse(response);

        } catch (IOException e) {
            appendLog("Error", "Error de comunicación: " + e.getMessage());
            disconnect();
        }
    }

    /**
     * Procesa la respuesta recibida del servidor.
     * Si es una imagen (captura de pantalla), abre el visor.
     * Si es texto, lo muestra en el log.
     * 
     * @param response Respuesta completa del servidor
     */
    private void processResponse(String response) {
        // Extraer el tipo de respuesta (OK o ERROR)
        String responseType = Protocol.parseCommand(response);
        String responseData = Protocol.parseArgument(response);

        if (responseType.equals(Protocol.RESP_OK)) {
            // ============================================================
            // RESPUESTA EXITOSA
            // ============================================================

            // Verificar si la respuesta contiene una imagen (captura de pantalla)
            if (responseData.startsWith(Protocol.RESP_IMG_PREFIX)) {
                // Extraer los datos Base64 de la imagen (después de "IMG:")
                String base64Image = responseData.substring(Protocol.RESP_IMG_PREFIX.length());

                appendLog("Servidor", "Captura de pantalla recibida. Abriendo visor...");

                // Abrir la ventana del visor de screenshots en el hilo de Swing
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        new ScreenshotViewer(base64Image);
                    }
                });

            } else {
                // Respuesta de texto normal, mostrar en el log
                // Decodificar el delimitador de tubería '|' de vuelta a saltos de línea reales
                String formattedText = responseData.replace("|", "\n");
                appendLog("Servidor", formattedText);
            }

        } else if (responseType.equals(Protocol.RESP_ERROR)) {
            // ============================================================
            // RESPUESTA DE ERROR
            // ============================================================
            appendLog("Error", responseData);

        } else {
            // Respuesta no reconocida
            appendLog("Servidor", response);
        }
    }

    // =====================================================================
    // MÉTODOS UTILITARIOS DE LA GUI
    // =====================================================================

    /**
     * Agrega un mensaje al área de log con timestamp y origen.
     * Hace scroll automático al final.
     * 
     * @param source Origen del mensaje (Sistema, Cliente, Servidor, Error)
     * @param message Contenido del mensaje
     */
    private void appendLog(String source, String message) {
        // Formatear: [HH:mm:ss] [Origen] Mensaje
        String timestamp = timeFormat.format(new Date());
        String formattedMessage = "[" + timestamp + "] [" + source + "] " + message + "\n";

        // Agregar al área de texto
        logArea.append(formattedMessage);

        // Hacer scroll automático al final del log
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    /**
     * Habilita o deshabilita todos los botones de comandos.
     * Se usan al conectar (habilitar) y desconectar (deshabilitar).
     * 
     * @param enabled true para habilitar, false para deshabilitar
     */
    private void setCommandButtonsEnabled(boolean enabled) {
        if (commandButtons != null) {
            for (JButton button : commandButtons) {
                button.setEnabled(enabled);
            }
        }
    }

    // =====================================================================
    // MÉTODO MAIN - PUNTO DE ENTRADA DEL CLIENTE
    // =====================================================================

    /**
     * Método principal - Inicia la aplicación cliente.
     * Configura el Look & Feel del sistema y crea la ventana.
     * 
     * @param args No se usan argumentos de línea de comandos
     */
    public static void main(String[] args) {
        // Ejecutar la creación de la GUI en el hilo de Swing (EDT)
        // Esto es una buena práctica para aplicaciones Swing
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    // Usar el Look & Feel del sistema operativo (más bonito)
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e) {
                    // Si falla, usar el Look & Feel por defecto de Java
                    System.out.println("No se pudo cargar el Look & Feel del sistema.");
                }

                // Crear y mostrar la ventana del cliente
                RemoteControlClient client = new RemoteControlClient();
                client.setVisible(true);
            }
        });
    }
}
