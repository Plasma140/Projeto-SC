@echo off

javac .\Client\IoTDevice.java
jar cfe IoTDevice3.jar Client.IoTDevice Client/*.class
java -jar .\IoTDevice3.jar localhost:12345 plasma140retro@gmail.comTrustedcers plasma140retro@gmail.comKeys plasma140retro 1 plasma140retro@gmail.com
