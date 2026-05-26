@echo off
REM ====================================================================
REM Script de compilación y ejecución - RemoteControlApp
REM ====================================================================
REM Este script compila todos los archivos Java del proyecto y
REM permite ejecutar el Servidor o el Cliente de forma sencilla.
REM ====================================================================

echo ====================================================
echo    RemoteControlApp - Compilación y Ejecución
echo ====================================================
echo.

REM Crear la carpeta bin si no existe (aquí se guardan los .class)
if not exist bin (
    mkdir bin
    echo [OK] Carpeta 'bin' creada.
)

REM Compilar todos los archivos Java
echo [COMPILANDO] Compilando archivos Java...
javac -d bin src\common\Protocol.java src\server\CommandExecutor.java src\server\ClientHandler.java src\server\RemoteControlServer.java src\client\ScreenshotViewer.java src\client\RemoteControlClient.java

REM Verificar si la compilación fue exitosa
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] La compilación falló. Revisa los errores arriba.
    pause
    exit /b 1
)

echo [OK] Compilación exitosa.
echo.

REM Menú de opciones
:menu
echo ====================================================
echo    ¿Qué deseas ejecutar?
echo ====================================================
echo    1. Servidor (ejecutar en la máquina a controlar)
echo    2. Cliente  (ejecutar en la máquina del operador)
echo    3. Salir
echo ====================================================
set /p opcion="Selecciona una opción (1, 2 o 3): "

if "%opcion%"=="1" goto servidor
if "%opcion%"=="2" goto cliente
if "%opcion%"=="3" goto salir

echo [ERROR] Opción inválida. Intenta de nuevo.
echo.
goto menu

:servidor
echo.
echo [INICIANDO] Servidor de Control Remoto...
echo.
cd bin
java server.RemoteControlServer
cd ..
goto menu

:cliente
echo.
echo [INICIANDO] Cliente de Control Remoto...
echo.
cd bin
java client.RemoteControlClient
cd ..
goto menu

:salir
echo.
echo ¡Hasta luego!
exit /b 0
