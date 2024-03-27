# Projeto SC

Os comandos seguintes só funcionam se executados no diretório que vem antes às pastas Server e Client

Comandos para compilar e executar o ficheiro .jar do Servidor:
1- javac .\Server\IoTServer.java
2- jar cfe IoTServer.jar Server.IoTServer Server/*.class
3- java -jar .\IoTServer.jar

Comandos para compilar e executar o ficheiro .jar do Cliente:
1- javac .\Client\IoTDevice.java
2- jar cfe IoTDevice.jar Client.IoTDevice Client/*.class
3- java -jar .\IoTDevice.jar

limitacoes:
users nao podem utilizar ":", nem " ", nem "-", nem ","
qualquer password pode ser utilizada
ao utilizar comando create o dominio nao pode utilizar ":", nem " ", nem "-", nem ","
Passo 5 e 6, tendo em conta que nao percebemos o que se queria dizer com "atestar", será sempre testado de forma a nao dar problemas
