@echo off

javac .\Client\IoTDevice.java
jar cfe IoTDevice2.jar Client.IoTDevice Client/*.class
java -jar .\IoTDevice2.jar localhost:12345 plasma140ab@gmail.comTrustedcers plasma140ab@gmail.comKeys plasma140ab 1 plasma140ab@gmail.com
