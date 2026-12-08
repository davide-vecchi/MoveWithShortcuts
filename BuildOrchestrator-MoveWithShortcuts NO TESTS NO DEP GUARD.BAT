
@ECHO OFF

REM Set codepage to UTF-8 (CHCP 65001) :
CHCP 65001 >NUL

ECHO SCRIPT DI LANCIO DEL PROGRAMMA BuildOrchestrator
ECHO PER FARGLI EFFETTUARE LA BUILD DI MoveWithShortcuts
ECHO SENZA ESEGUIRE I TEST
ECHO E SENZA LA GUARDIA PER LE DIPENDENZE NON DICHIARATE.
ECHO.

ECHO Cartella attuale :
CD
ECHO.

PAUSE

java -Dfile.encoding=UTF-8 ^
     -jar "C:\BuildOrchestrator\BuildOrchestrator.jar" ^
          "H:\Users\Davide\Davide\Sviluppo\REPOS\FileTools\MoveWithShortcuts\Build List MoveWithShortcuts NO TESTS.TXT"

SET "BO_EXIT=%ERRORLEVEL%"
IF NOT "%BO_EXIT%"=="0" (
	ECHO.
	ECHO BUILD FAILED : BuildOrchestrator exited with code %BO_EXIT%. See its "Exit code :" line above.
	PAUSE
	EXIT /B %BO_EXIT%
)

PAUSE
