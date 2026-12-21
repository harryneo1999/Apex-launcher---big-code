@rem Gradle startup script for Windows
@echo off
set APP_HOME=%~dp0
set APP_HOME=%APP_HOME:~0,-1%
set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar
"%JAVA_EXE%" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
