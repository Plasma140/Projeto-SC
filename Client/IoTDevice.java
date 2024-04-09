package Client;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Scanner;

import javax.imageio.ImageIO;
import javax.net.ssl.SSLSocket;

public class IoTDevice {
    
    public static void main(String[] args) {  
            System.err.println("Entrou");
            IoTDevice myClient2 = new IoTDevice();

            SSLSocket cSoc = null;
            String user = null;
            String pass = null;
            String dev_id = null;
            Scanner sc = new Scanner(System.in);

        try {
            cSoc = (SSLSocket) new Socket("localhost", 12345);

            ObjectInputStream in = new ObjectInputStream(cSoc.getInputStream());
            ObjectOutputStream out = new ObjectOutputStream(cSoc.getOutputStream());
            //File write = new File("Ficheiro_Client-Server");
            //FileOutputStream out = new FileOutputStream(write);
            //OutputStream outStream = new BufferedOutputStream(out);
            //
//
            //File read = new File("Ficheiro_Server-Client");
            //FileInputStream in = new FileInputStream(read);
            //InputStream inStream = new BufferedInputStream(in);

            System.err.println("Introduzir Username");
            user = sc.nextLine();
            System.err.println("Introduzir Password");
            pass = sc.nextLine();
            
            //String userPass = user+":"+pass+"\n Regist";
            //byte[] bufferOut = userPass.getBytes();
            //outStream.write(bufferOut, 0, 1024);
            //byte[] bufferIn = new byte[1024];
            //int bytesRead;
        
            //// Loop para ler os dados até alcançar o fim do arquivo
            //while ((bytesRead = inStream.read(bufferIn)) != -1) {
            //    String data = new String(bufferIn, 0, bytesRead);
            //}
            out.writeObject(user);// Escreve user
            out.writeObject(pass);// Escreve pass
            String fromServer = (String) in.readObject();//Lê se o user foi encontrado
            String autentication = (String) in.readObject();//Lê se o user está autenticado
            Boolean correctPass = (Boolean) in.readObject();//Lê se a pass está certa
            if (correctPass) {
                System.err.println(fromServer + autentication);
            }
            else {
                System.err.print(fromServer);
            }
            while (!correctPass) {
                System.err.println(autentication);
                System.err.println("Introduzir Password");
                pass = sc.nextLine();
                out.writeObject(pass);// Escreve pass caso esteja errada
                autentication = (String) in.readObject();//Lê se a pass está errada | novo user
                correctPass = (Boolean) in.readObject();//Lê se a pass está certa
                if (correctPass) {
                    System.err.println(fromServer + autentication);
                }
            }
/*************************************************************************************************************************************/
            Boolean correctDev_id = false;
            Boolean existId = false;
            System.err.println("Por favor introduza um numero inteiro para identificar o seu dispositivo");
            dev_id = sc.nextLine();
            if (dev_id.equals("")) {
                while (!existId) {
                    System.err.println("Por favor introduza um numero inteiro para identificar o seu dispositivo");
                    dev_id = sc.nextLine();
                    if (!dev_id.equals("")) {
                        existId = true;
                    }
                }
            }

            out.writeObject(dev_id);// Escreve dev_id
            
            correctDev_id = (Boolean) in.readObject();// Lê se a dev_id já existe ou não
            while (!correctDev_id) {
                System.err.println("NOK-DEVID # Identificador já em uso");
                System.err.println("Por favor introduza um numero inteiro diferente para identificar o seu dispositivo");
                dev_id = sc.nextLine();

                out.writeObject(dev_id);// Escreve dev_id
            
                correctDev_id = (Boolean) in.readObject();// Lê se a dev_id já existe ou não
            }
            if (correctDev_id) {
                System.err.println("OK-DEVID # Identificador aceite");
            }
/*************************************************************************************************************************************/

            String ficheiro_class = "IoTDevice.class";
            String nomeFicheiro = "IoTDevice";
            Boolean testado = false;
            String comando_completo = null;

            File IoTDevice = new File(ficheiro_class);

            String tamanhoFicheiro = Long.toString(IoTDevice.length());

            out.writeObject(tamanhoFicheiro);//Escreve o tamanho do ficheiro
            out.writeObject(nomeFicheiro);//Escreve o tamanho do ficheiro

            testado = (Boolean) in.readObject();

            if (testado) {
                System.err.println("OK-TESTED\n");
                
                while (true) {
                    System.err.println("Comandos disponiveis");
                    System.err.println("- CREATE <dm> # Criar domínio - utilizador é Owner");
                    System.err.println("- ADD <user1> <dm> # Adicionar utilizador <user1> ao domínio <dm>");
                    System.err.println("- RD <dm> # Registar o Dispositivo atual no domínio <dm>");
                    System.err.println("- ET <float> # Enviar valor <float> de Temperatura para o servidor.");
                    System.err.println("- EI <filename.jpg> # Enviar Imagem <filename.jpg> para o servidor.");
                    System.err.println("- RT <dm> # Receber as últimas medições de Temperatura de cada dispositivo do domínio <dm>, desde que o utilizador tenha permissões.");
                    System.err.println("- RI <user-id>:<dev_id> # Receber o ficheiro Imagem do dispositivo <user-id>:<dev_id> do servidor, desde que o utilizador tenha permissões.");
    
                    comando_completo = sc.nextLine();
                    String comando = comando_completo.substring(0, comando_completo.indexOf(" ")).toLowerCase();
                    String  parametros = comando_completo.substring(comando_completo.indexOf(" ")+1, comando_completo.length());
                    if (comando.equals("et")) {
                        try {
                            @SuppressWarnings("unused")
                            Float parametro = Float.parseFloat(parametros);

                            out.writeObject(comando);//Escreve o comando
                            out.writeObject(parametros);//Escreve os parametros
                            System.err.println(in.readObject());// Lê os OK's e o NOK's

                        } catch (NumberFormatException e) {
                            System.err.println("NOK");
                        }
                    }
                    else if (comando.equals("rt")) {

                        out.writeObject(comando);//Escreve o comando
                        out.writeObject(parametros);//Escreve os parametros

                        Boolean validate = (Boolean) in.readObject();
                        if (validate) {
                            int tempSize = in.readInt();
                            
                            byte[] streamImagem = in.readNBytes(tempSize*4);
                            
                            File temps = new File("Client/temps.txt");
                            OutputStream os = new FileOutputStream(temps);
                            os.write(streamImagem);
                            os.close();
                            System.err.println((String) in.readObject() + "," + temps.length() + " (long), seguido de " + temps.length() + " bytes de dados");// Lê os OK's e o NOK's
                        }
                        else {
                            System.err.println((String) in.readObject());// Lê os OK's e o NOK's
                        }
                        
                    }
                    else if (comando.equals("ei")) {
                        
                        File image = new File("Client/" + parametros);
                        if (!image.exists()) {
                            System.err.println("NOK");
                        }
                        else {
                            out.writeObject(comando);//Escreve o comando
                            out.writeObject(parametros);//Escreve os parametros

                            BufferedImage imagem = ImageIO.read(image);
                            ImageIO.write(imagem, "jpg", out);
                            out.writeObject("");

                            System.err.println((String) in.readObject());// Lê os OK's e o NOK's
                        }
                    }
                    else if (comando.equals("ri")) {
                        out.writeObject(comando);//Escreve o comando
                        out.writeObject(parametros);//Escreve os parametros
                        
                        Long imageSize = in.readLong();//tamanho da imagem
                        System.err.println((String) in.readObject() + "," + imageSize + " (long), seguido de " + imageSize + " bytes de dados");// Lê os OK's e o NOK's
                        
                        String imageName = (String) in.readObject();//nome da imagem

                        BufferedImage imagem = ImageIO.read(in);
                        File image = new File("Client/" + imageName);
                        ImageIO.write(imagem, "jpg", image);
                        System.err.print(in.readObject()); //força a leitura da imagem a terminar
                        //OutputStream os = new FileOutputStream(image);
                        //byte[] imageData = new byte[1024*4];
                        //int bytesRead;
                        //while ((bytesRead = in.read(imageData)) != -1) {
                        //    os.write(imageData, 0, bytesRead);
                        //}
                        //os.close();

                    }
                    else {
                        if (comando.toLowerCase().equals("create") && parametros.equals(null)) {
                            System.err.println("Por favor inserir o comando corretamente");
                        }
                        else {
                        out.writeObject(comando);//Escreve o comando
                        out.writeObject(parametros);//Escreve os parametros
                        System.err.println((String) in.readObject());// Lê os OK's e o NOK's
                        }
                    }
                }
            }
            else {
                System.err.println("NOK-TESTED");
            }
                

/*************************************************************************************************************************************/



/*************************************************************************************************************************************/
            out.close();
            in.close();
            sc.close();

            cSoc.close();

        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
        }
    }
//-------------------------------------------------//
    public void connect() {
        SSLSocket cSoc = null;

        try {
            cSoc = (SSLSocket) new Socket("localhost", 12345    );
        } catch (IOException e) {
            System.err.println(e.getMessage());
			System.exit(-1);
        }

        while(true) {
			ClientThread newClientThread = new ClientThread(cSoc);
            newClientThread.start();
		}

    }

    class ClientThread extends Thread {

        private SSLSocket socket = null;
        private String user = null;
        private String pass = null;
        private Scanner sc = new Scanner(System.in);

        ClientThread(SSLSocket cSoc) {
            socket = cSoc;
        }

        public void run() {
            try {
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());

                System.err.println("Introduzir Username");
                user = sc.nextLine();
                System.err.println("Introduzir Password");
                pass = sc.nextLine();

                try {
                    out.writeObject(user);
                    out.writeObject(pass);
                    Boolean aut = in.readBoolean();
                    String fromServer = (String) in.readObject();
                    System.err.println(aut + "/n" + fromServer);
                } catch (ClassNotFoundException e) {
                    e.printStackTrace();
                }

                out.close();
                in.close();

                socket.close();;

            } catch (IOException e) {
                e.printStackTrace();
            }

        }

    }

}
