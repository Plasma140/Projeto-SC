@echo off

javac .\Server\IoTServer.java
jar cfe IoTServer.jar Server.IoTServer Server/*.class
java -jar .\IoTServer.jar 12345 server myKeys server JGWuHN93BuM4N3g7Q7xs