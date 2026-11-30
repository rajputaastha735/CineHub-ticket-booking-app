@echo off
REM ============================================================================
REM FR number(s) implemented here: Application Launcher for movie-booking
REM ============================================================================
echo Starting Online Movie Ticket Booking System (movie-booking)...
set "JAVA_HOME=C:\Users\AASTHA RAJPUT\.jdks\jdk-21"
set "PATH=%JAVA_HOME%\bin;C:\Users\AASTHA RAJPUT\.jdks\apache-maven-3.9.9\bin;%PATH%"

echo.
echo Launching Spring Boot server on http://localhost:8080 ...
mvn spring-boot:run
pause
