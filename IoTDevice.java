
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Scanner;

public class IoTDevice {
    
    public static void main(String[] args) {  
            System.err.println("Entrou");
            IoTDevice myClient2 = new IoTDevice();

            Socket cSoc = null;
            String user = null;
            String pass = null;
            String dev_id = null;
            Scanner sc = new Scanner(System.in);

        try {
            cSoc = new Socket("localhost", 23456);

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
            System.err.println("Por favor introduza um numero inteiro para identificar o seu dispositivo");
            dev_id = sc.nextLine();

            out.writeObject(dev_id);// Escreve dev_id
            
            correctDev_id = (Boolean) in.readObject();// Lê se a dev_id já existe ou não
            while (!correctDev_id) {
                System.err.println("Identificador já em uso");
                System.err.println("Por favor introduza um numero inteiro diferente para identificar o seu dispositivo");
                dev_id = sc.nextLine();

                out.writeObject(dev_id);// Escreve dev_id
            
                correctDev_id = (Boolean) in.readObject();// Lê se a dev_id já existe ou não
            }
            if (correctDev_id) {
                System.err.println("Identificador aceite");
            }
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
        Socket cSoc = null;

        try {
            cSoc = new Socket("localhost", 23456);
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

        private Socket socket = null;
        private String user = null;
        private String pass = null;
        private Scanner sc = new Scanner(System.in);

        ClientThread(Socket cSoc) {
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

                socket.close();

            } catch (IOException e) {
                e.printStackTrace();
            }

        }

    }

}
