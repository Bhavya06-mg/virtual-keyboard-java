@echo off
SET OPENCV_HOME=C:\opencv
SET OPENCV_JAR=%OPENCV_HOME%\build\java\opencv-490.jar
SET OPENCV_DLL=%OPENCV_HOME%\build\java\x64

mkdir out
mkdir models

javac -encoding UTF-8 -cp ".;%OPENCV_JAR%" src\*.java -d out\
java -cp ".;%OPENCV_JAR%;out" ^
     -Djava.library.path="%OPENCV_DLL%" ^
     Main