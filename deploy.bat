@echo off
setlocal

@rem ##########################################################################
@rem  deploy.bat
@rem  Pasos para compilar la app y dejar el APK en el Desktop:
@rem    1) Compila el APK de debug (gradlew assembleDebug).
@rem    2) Verifica que el APK se haya generado.
@rem    3) Copia el APK al Desktop del usuario.
@rem    4) (Opcional) Intenta instalarlo si hay un emulador/dispositivo.
@rem  Uso: deploy.bat            -> compila + copia (+ instala si hay device)
@rem       deploy.bat --no-install -> solo compila + copia, sin instalar
@rem ##########################################################################

set "PROJECT_DIR=%~dp0"
set "APK_PATH=%PROJECT_DIR%app\build\outputs\apk\debug\app-debug.apk"
set "DEST=%USERPROFILE%\Desktop\wallet-app-debug.apk"

set "DO_INSTALL=1"
if /I "%~1"=="--no-install" set "DO_INSTALL=0"

echo === [1/3] Compilando el APK de debug ===
call "%PROJECT_DIR%gradlew.bat" assembleDebug --console=plain
if errorlevel 1 (
    echo.
    echo ERROR: la compilacion fallo.
    exit /b 1
)

echo.
echo === [2/3] Verificando el APK ===
if not exist "%APK_PATH%" (
    echo ERROR: no se encontro el APK en "%APK_PATH%"
    exit /b 1
)

echo.
echo === [3/3] Copiando APK al Desktop ===
copy /Y "%APK_PATH%" "%DEST%" >nul
if errorlevel 1 (
    echo ERROR: no se pudo copiar el APK al Desktop.
    exit /b 1
)
echo APK copiado a: %DEST%

if "%DO_INSTALL%"=="1" (
    echo.
    echo === [opcional] Instalando en emulador/dispositivo si hay alguno conectado ===
    call "%PROJECT_DIR%gradlew.bat" installDebug --console=plain
    if errorlevel 1 (
        echo AVISO: no se pudo instalar ^(probablemente no hay device conectado^). El APK ya esta en el Desktop.
    ) else (
        echo Instalacion completada.
    )
)

echo.
echo === Listo ===
endlocal
