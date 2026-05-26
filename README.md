# 🖥️ RemoteControlApp — Control Remoto por Sockets TCP

## Descripción General

Aplicación de control remoto por red local utilizando **sockets TCP en Java**.
Permite al operador (cliente) enviar comandos a una máquina remota (servidor)
para ejecutar diversas acciones de forma remota.

## Funcionalidades

| # | Funcionalidad          | Descripción                                        |
|---|------------------------|----------------------------------------------------|
| 1 | Abrir Aplicación       | Abre cualquier programa en la máquina remota       |
| 2 | Cerrar Aplicación      | Cierra un proceso por nombre                       |
| 3 | Listar Procesos        | Muestra los procesos activos de la máquina remota  |
| 4 | Mostrar Alerta         | Muestra un mensaje emergente en la máquina remota  |
| 5 | Captura de Pantalla    | Toma y envía una captura de la pantalla remota     |
| 6 | Información del Sistema| Obtiene info del OS, RAM, CPU, IP del equipo remoto|

## Requisitos

- **Java JDK 8** o superior instalado en ambas máquinas
- Ambas máquinas en la **misma red local** (LAN o WiFi)
- El **puerto 9090** debe estar libre y no bloqueado por firewall
- Sistema operativo **Windows** (los comandos del servidor usan tasklist/taskkill)

## Estructura del Proyecto

```
src/
├── common/
│   └── Protocol.java               ← Constantes del protocolo TCP
├── server/
│   ├── RemoteControlServer.java     ← Servidor TCP principal
│   ├── ClientHandler.java           ← Hilo para cada cliente
│   └── CommandExecutor.java         ← Lógica de los 6 comandos
└── client/
    ├── RemoteControlClient.java     ← Cliente TCP con GUI Swing
    └── ScreenshotViewer.java        ← Visor de capturas remotas
```

## Compilación

Desde la raíz del proyecto:

```bash
mkdir bin
javac -d bin src/common/*.java src/server/*.java src/client/*.java
```

O usa el script incluido:

```bash
compile_and_run.bat
```

## Ejecución

### 1. Iniciar el Servidor (en la máquina a controlar)

```bash
cd bin
java server.RemoteControlServer
```

El servidor mostrará su IP local y quedará esperando conexiones.

### 2. Iniciar el Cliente (en la máquina del operador)

```bash
cd bin
java client.RemoteControlClient
```

Se abrirá la interfaz gráfica. Ingresa la IP del servidor y presiona **Conectar**.

### 3. Usar los Comandos

Una vez conectado, usa los 6 botones para enviar comandos:

- **Abrir Aplicación**: Ingresa el nombre del programa (ej: `notepad.exe`, `calc.exe`)
- **Cerrar Aplicación**: Ingresa el nombre del proceso a cerrar (ej: `notepad.exe`)
- **Listar Procesos**: Muestra todos los procesos activos del servidor
- **Mostrar Alerta**: Ingresa un mensaje que aparecerá en la máquina remota
- **Captura de Pantalla**: Toma y muestra una captura de la pantalla remota
- **Info del Sistema**: Muestra la información del sistema operativo remoto

## Protocolo TCP

```
Comando:    ACCION:ARGUMENTO
Respuesta:  OK:datos  ó  ERROR:mensaje

Ejemplos:
  OPEN:notepad.exe     → OK:Aplicación abierta exitosamente
  KILL:notepad.exe     → OK:Proceso terminado
  LIST_PROCS           → OK:<lista de procesos>
  ALERT:Hola mundo     → OK:Alerta mostrada
  SCREENSHOT           → OK:IMG:<base64>
  SYS_INFO             → OK:<info del sistema>
```

## Notas Importantes

- Si el firewall bloquea la conexión, agrega una excepción para el puerto 9090
- Para pruebas en la misma máquina, usa `127.0.0.1` como IP del servidor
- Para conocer la IP del servidor, ejecuta `ipconfig` en su terminal
