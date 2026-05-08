@echo off
setlocal EnableDelayedExpansion

:: ============================================================
::  DemoDMS - Start-Script
::  Startet automatisch mit PostgreSQL oder H2 (Fallback)
:: ============================================================

set "PROJECT_DIR=%~dp0"
set "BACKEND_DIR=%PROJECT_DIR%backend"
set "COMPOSE_FILE=%PROJECT_DIR%docker-compose.yml"
set "MVNW=%BACKEND_DIR%\mvnw.cmd"
set "MVN_FALLBACK=D:\DevelopmentTools\apache-maven-3.9.6\bin\mvn.cmd"
set "SPRING_PROFILE=default"

title DemoDMS - Startup

echo.
echo  +------------------------------------------------------+
echo  ^|         DemoDMS - Start-Script                       ^|
echo  ^|         Spring Boot 3.3.5  ^|  Java 21                ^|
echo  +------------------------------------------------------+
echo.

:: ------------------------------------------------------------
:: 1. Java pruefen
:: ------------------------------------------------------------
echo [1/4] Pruefe Java...
java -version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo  [FEHLER] Java nicht gefunden! Bitte Java 21+ installieren.
    echo           Download: https://adoptium.net/
    pause
    exit /b 1
)
echo  [OK] Java gefunden.

:: ------------------------------------------------------------
:: 2. Maven ermitteln
:: ------------------------------------------------------------
echo [2/4] Pruefe Maven...
set "MVN_CMD="

if exist "%MVNW%" (
    set "MVN_CMD=%MVNW%"
    echo  [OK] Maven Wrapper: %MVNW%
    goto :maven_ok
)

if exist "%MVN_FALLBACK%" (
    set "MVN_CMD=%MVN_FALLBACK%"
    echo  [OK] Maven: %MVN_FALLBACK%
    goto :maven_ok
)

where mvn.cmd >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    set "MVN_CMD=mvn.cmd"
    echo  [OK] Maven im System-PATH.
    goto :maven_ok
)

echo  [FEHLER] Kein Maven gefunden!
pause
exit /b 1

:maven_ok

:: ------------------------------------------------------------
:: 3. Docker pruefen - automatischer Fallback auf H2
:: ------------------------------------------------------------
echo [3/4] Pruefe Docker...
docker info >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo  [WARN] Docker nicht erreichbar - starte automatisch mit H2-Datenbank.
    echo  [WARN] Hinweis: RAG/Embedding nicht verfuegbar, alle anderen Features OK.
    set "SPRING_PROFILE=h2dev"
    goto :start_backend
)

echo  [OK] Docker laeuft.
echo  [INFO] Starte PostgreSQL via docker-compose...
docker-compose -f "%COMPOSE_FILE%" up -d
if %ERRORLEVEL% NEQ 0 (
    echo  [FEHLER] docker-compose fehlgeschlagen - Fallback auf H2.
    set "SPRING_PROFILE=h2dev"
    goto :start_backend
)

echo  [INFO] Warte auf PostgreSQL...
set /a WAIT_COUNT=0
:wait_loop
    timeout /t 2 /nobreak >nul
    docker-compose -f "%COMPOSE_FILE%" exec -T postgres pg_isready -U demodms >nul 2>&1
    if %ERRORLEVEL% EQU 0 goto :postgres_ready
    set /a WAIT_COUNT+=2
    if !WAIT_COUNT! GEQ 30 (
        echo  [WARN] PostgreSQL Timeout - Fallback auf H2.
        set "SPRING_PROFILE=h2dev"
        goto :start_backend
    )
    echo    ... warte !WAIT_COUNT!s
    goto :wait_loop

:postgres_ready
echo  [OK] PostgreSQL bereit.

:: ------------------------------------------------------------
:: 4. Spring Boot starten
:: ------------------------------------------------------------
:start_backend
echo [4/4] Starte DemoDMS Backend...
echo.
echo  +-------------------------------------------------+
if "%SPRING_PROFILE%"=="h2dev" (
    echo  ^|  Modus   : H2 In-Memory ^(kein Docker noetig^)  ^|
) else (
    echo  ^|  Modus   : PostgreSQL ^(vollstaendig^)           ^|
)
echo  ^|  Port    : 8081                                 ^|
echo  ^|  UI      : http://localhost:8081/               ^|
echo  ^|  Swagger : http://localhost:8081/api/docs       ^|
echo  ^|  Login   : admin / admin123                     ^|
echo  +-------------------------------------------------+
echo.

cd /d "%BACKEND_DIR%"

if "%SPRING_PROFILE%"=="h2dev" (
    call "%MVN_CMD%" spring-boot:run -Dspring-boot.run.profiles=h2dev
) else (
    call "%MVN_CMD%" spring-boot:run
)

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo  [FEHLER] Backend beendet mit Fehler. Siehe Ausgabe oben.
)

echo.
echo  DemoDMS wurde beendet.
pause
endlocal
