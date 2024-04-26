@echo off

javac .\Client\IoTDevice.java
jar cfe IoTDevice1.jar Client.IoTDevice Client/*.class
java -jar .\IoTDevice1.jar localhost:12345 andrebelo03@gmail.comTrustedcers andrebelo03@gmail.comKeys andrebelo03 1 andrebelo03@gmail.com
