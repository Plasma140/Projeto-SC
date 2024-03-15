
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
            out.writeObject(user);
            out.writeObject(pass);
            String fromServer = (String) in.readObject();
            String autentication = (String) in.readObject();
            Boolean correctPass = (Boolean) in.readObject(); //mudar para writeObject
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
                out.writeObject(pass);
                autentication = (String) in.readObject();
                correctPass = (Boolean) in.readObject();;
                if (correctPass) {
                    System.err.println(fromServer + autentication);
                }
            }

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
