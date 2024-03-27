# Makefile para compilar e executar o iotServer.java

# Comando do compilador Java
JAVAC = javac
# Comando para executar o programa Java
JAVA = java
# Opções para o compilador Java
JAVAC_FLAGS = -d bin
# Diretório onde o código fonte Java está localizado
SRC_DIR = Server
# Diretório onde os arquivos de classe serão gerados
BUILD_DIR = bin

# Lista de arquivos fonte Java
SOURCES = $(wildcard $(SRC_DIR)/*.java)
# Lista de arquivos de classe correspondentes
CLASSES = $(SOURCES:$(SRC_DIR)/%.java=$(BUILD_DIR)/%.class)

# Regra padrão para compilar todos os arquivos .java
all: $(CLASSES)

# Regra para compilar cada arquivo .java individualmente
$(BUILD_DIR)/%.class: $(SRC_DIR)/%.java
    $(JAVAC) $(JAVAC_FLAGS) $<

# Regra para executar o programa
run: all
    $(JAVA) -cp $(BUILD_DIR) iotServer

# Regra para limpar arquivos gerados
clean:
    rm -rf $(BUILD_DIR)/*

# Fazer com que as regras 'run' e 'clean' não sejam confundidas com arquivos chamados 'run' ou 'clean'
.PHONY: all run clean
