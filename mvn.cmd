@echo off
set "JAVA_HOME=%~dp0.tools\jdk17\jdk-17.0.21.1+2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "MAVEN_HOME=%~dp0.tools\apache-maven-3.9.9"
"%MAVEN_HOME%\bin\mvn.cmd" -Dmaven.repo.local="%~dp0.m2\repository" %*
