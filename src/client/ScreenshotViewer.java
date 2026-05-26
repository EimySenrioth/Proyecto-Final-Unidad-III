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
 * ARCHIVO: ScreenshotViewer.java
 * DESCRIPCIÓN: Ventana secundaria que muestra las capturas de pantalla
 *              recibidas desde el servidor remoto. Decodifica la imagen
 *              de Base64, la muestra escalada en un JLabel y permite
 *              guardarla como archivo PNG en disco.
 * ====================================================================
 */
package client;

// Importaciones de Swing para la interfaz gráfica
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JFileChooser;
import javax.swing.ImageIcon;

import javax.swing.filechooser.FileNameExtensionFilter;

// Importaciones de AWT para manejo de imágenes y layout
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;


// Importaciones para decodificación Base64 y escritura de archivos
import java.util.Base64;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

// Importación para eventos de botones
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * ScreenshotViewer - Visor de capturas de pantalla remotas.
 * 
 * Esta ventana se abre cuando el cliente recibe una captura de pantalla
 * del servidor. Muestra la imagen escalada y permite guardarla en disco.
 */
public class ScreenshotViewer extends JFrame {

    /** La imagen original sin escalar (para guardar en alta resolución) */
    private BufferedImage originalImage;

    /** Label donde se muestra la imagen */
    private JLabel imageLabel;

    /**
     * Constructor - Crea la ventana del visor con la imagen codificada.
     * 
     * @param base64Image Imagen codificada en Base64 recibida del servidor
     */
    public ScreenshotViewer(String base64Image) {
        // Configurar la ventana
        setTitle("Captura de Pantalla Remota");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // Solo cierra esta ventana
        setLayout(new BorderLayout());

        try {
            // ============================================================
            // DECODIFICAR LA IMAGEN BASE64
            // ============================================================
            // 1. Decodificar el string Base64 a bytes
            byte[] imageBytes = Base64.getDecoder().decode(base64Image);

            // 2. Convertir los bytes a un BufferedImage
            ByteArrayInputStream bais = new ByteArrayInputStream(imageBytes);
            originalImage = ImageIO.read(bais);
            bais.close();

            // ============================================================
            // ESCALAR LA IMAGEN para que quepa en la ventana
            // ============================================================
            // Calcular tamaño escalado manteniendo la proporción
            int maxWidth = 900;
            int maxHeight = 600;
            int originalWidth = originalImage.getWidth();
            int originalHeight = originalImage.getHeight();

            // Calcular la escala manteniendo la proporción (aspect ratio)
            double scaleX = (double) maxWidth / originalWidth;
            double scaleY = (double) maxHeight / originalHeight;
            double scale = Math.min(scaleX, scaleY); // Usar la escala más pequeña

            int scaledWidth = (int) (originalWidth * scale);
            int scaledHeight = (int) (originalHeight * scale);

            // Escalar la imagen suavemente
            Image scaledImage = originalImage.getScaledInstance(
                scaledWidth, scaledHeight, Image.SCALE_SMOOTH
            );

            // ============================================================
            // MOSTRAR LA IMAGEN EN LA VENTANA
            // ============================================================
            imageLabel = new JLabel(new ImageIcon(scaledImage));
            imageLabel.setHorizontalAlignment(JLabel.CENTER);

            // Envolver en un JScrollPane por si la imagen es muy grande
            JScrollPane scrollPane = new JScrollPane(imageLabel);
            add(scrollPane, BorderLayout.CENTER);

            // ============================================================
            // PANEL DE BOTONES (parte inferior)
            // ============================================================
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));

            // Botón para guardar la imagen como archivo PNG
            JButton saveButton = new JButton("Guardar como PNG");
            saveButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    saveImageToFile();
                }
            });
            buttonPanel.add(saveButton);

            // Botón para cerrar la ventana
            JButton closeButton = new JButton("Cerrar");
            closeButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    dispose(); // Cerrar solo esta ventana
                }
            });
            buttonPanel.add(closeButton);

            // Información del tamaño original
            JLabel infoLabel = new JLabel(
                "  Resolución original: " + originalWidth + "x" + originalHeight + " px"
            );
            buttonPanel.add(infoLabel);

            add(buttonPanel, BorderLayout.SOUTH);

            // ============================================================
            // CONFIGURACIÓN FINAL DE LA VENTANA
            // ============================================================
            setSize(scaledWidth + 40, scaledHeight + 80);
            setLocationRelativeTo(null); // Centrar en pantalla
            setVisible(true);

        } catch (IOException e) {
            // Si hay error al decodificar, mostrar mensaje de error
            imageLabel = new JLabel("Error al cargar la imagen: " + e.getMessage());
            imageLabel.setHorizontalAlignment(JLabel.CENTER);
            add(imageLabel, BorderLayout.CENTER);
            setSize(400, 200);
            setLocationRelativeTo(null);
            setVisible(true);
        }
    }

    /**
     * Abre un diálogo para guardar la captura de pantalla como archivo PNG.
     * Guarda la imagen ORIGINAL (sin escalar) para máxima calidad.
     */
    private void saveImageToFile() {
        // Crear un selector de archivos con filtro para PNG
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Guardar Captura de Pantalla");
        fileChooser.setSelectedFile(new File("captura_remota.png"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Imagen PNG", "png"));

        // Mostrar el diálogo de guardar
        int result = fileChooser.showSaveDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                // Guardar la imagen ORIGINAL (no la escalada) como PNG
                File outputFile = fileChooser.getSelectedFile();

                // Asegurar que tenga extensión .png
                if (!outputFile.getName().toLowerCase().endsWith(".png")) {
                    outputFile = new File(outputFile.getAbsolutePath() + ".png");
                }

                ImageIO.write(originalImage, "png", outputFile);
                System.out.println("Captura guardada en: " + outputFile.getAbsolutePath());

            } catch (IOException ex) {
                System.out.println("Error al guardar la imagen: " + ex.getMessage());
            }
        }
    }
}
