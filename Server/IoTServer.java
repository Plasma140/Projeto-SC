package Server;
/***************************************************************************
*   Seguranca e Confiabilidade 2020/21
*
*
***************************************************************************/

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Scanner;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

import javax.imageio.ImageIO;

//Servidor myServer

public class IoTServer{

	private static ArrayList<String> devices_id;

	public static void main(String[] args) {
		System.out.println("servidor: main");
		IoTServer server = new IoTServer();
		devices_id = new ArrayList<String>();
		server.startServer();
	}

	public void startServer (){
		ServerSocket sSoc = null;

        
		try {
			sSoc = new ServerSocket(12345);
		} catch (IOException e) {
			System.err.println(e.getMessage());
			System.exit(-1);
		}
         
		while(true) {
			try {
				Socket inSoc = sSoc.accept();
				ServerThread newServerThread = new ServerThread(inSoc);
				newServerThread.start();
		    }
		    catch (IOException e) {
		        e.printStackTrace();
		    }
		    
		}
		//sSoc.close();
	}


	//Threads utilizadas para comunicacao com os clientes
	class ServerThread extends Thread {

		private Socket socket = null;

		ServerThread(Socket inSoc) {
			socket = inSoc;
			System.out.println("thread do server para cada cliente");
		}
 
		@Override
		public void run(){
			try {
				ObjectOutputStream outStream = new ObjectOutputStream(socket.getOutputStream());
				ObjectInputStream inStream = new ObjectInputStream(socket.getInputStream());

				String user = null;
				String passwd = null;
				String user_pass = null;
				Boolean correctPass = false;
				Boolean userFound = false;
				String dev_id = null;

				String f = "Server/users.txt";
				File users = new File(f);
				Scanner sFile = new Scanner(users);
				FileWriter fWriter = new FileWriter(f, true);

				user = (String)inStream.readObject();//Lê o user
				passwd = (String)inStream.readObject();//Lê a pass
				user_pass = user + ":" + passwd;
				System.out.println("thread: depois de receber a password e o user");
				
				if(!sFile.hasNextLine()) {
					outStream.writeObject("Novo User Registado."); //autentication
					outStream.writeObject("Username nao encontrado.\n"); //fromServer
					outStream.writeObject(true); //correcPass
					userFound = true;
					fWriter.write(user_pass + "\n");
				}
				else {
					while(sFile.hasNextLine()) {
						String user_pass_file = sFile.nextLine();
						int index = user_pass_file.indexOf(":");
						String user_file = user_pass_file.substring(0, index);
						String pass_file = user_pass_file.substring(index + 1);
						
						if (user.equals(user_file)) {
							outStream.writeObject("Username correto\n"); //fromServer
							if(passwd.equals(pass_file)) {
								outStream.writeObject("Utilizador autenticado"); //autentication
								outStream.writeObject(true); //correcPass
								userFound = true;
								break;
							}
							else {
								while (!correctPass) {
									outStream.writeObject("Password Incorreta"); //autentication
									outStream.writeObject(false); //correctPass
									passwd = (String)inStream.readObject();//Lê a pass outra vez
									if (passwd.equals(pass_file)) {
										outStream.writeObject("Utilizador autenticado"); //autentication
										outStream.writeObject(true); //correcPass
										correctPass = true;
										userFound = true;
										break;
									}
								}
							}
						}
					}
				}
				if (!userFound) {
					outStream.writeObject("Username nao encontrado.\n"); //fromServer
					outStream.writeObject("Novo User Registado."); //autentication
					outStream.writeObject(true); //correcPass
					fWriter.write(user_pass + "\n");
				}
				sFile.close();
/*************************************************************************************************************************************/
				System.err.println("device_id");
				dev_id = (String)inStream.readObject();//Lê o dev_id
				String user_dev_id = user + ":" + dev_id;
				while (devices_id.contains(user_dev_id)) {
					outStream.writeObject(false);//Escreve que o dev_id existe
					dev_id = (String)inStream.readObject();//Lê o dev_id
					user_dev_id = user + ":" + dev_id;
					if (!devices_id.contains(user_dev_id)) {
						outStream.writeObject(true);//Escreve que o dev_id não existe
					}
				}
				if (!devices_id.contains(user_dev_id)) {
					outStream.writeObject(true);//Escreve que o dev_id não existe
					devices_id.add(user_dev_id);
				}
				System.err.println(devices_id);
/*************************************************************************************************************************************/
				String app = "Server/app.txt";
				File apps = new File(app);
				Scanner aFile = new Scanner(apps);
				FileWriter aWriter = new FileWriter(app, true);

				String tamanhoFicheiro = (String) inStream.readObject();//Lê o tamanho do ficheiro
				String nomeFicheiro = (String) inStream.readObject();//Lê o nome do ficheiro
				Boolean testado = false;
				if (!aFile.hasNextLine()) {
					aWriter.write(nomeFicheiro + ":" + tamanhoFicheiro);
					testado = true;
				}
				else {
					while (aFile.hasNextLine()) {
						String line = aFile.nextLine();
						String nomeF = line.substring(0, line.indexOf(":"));
						String tamanhoF = line.substring(line.indexOf(":") + 1, line.length());
						if (nomeF.equals(nomeFicheiro) && tamanhoF.equals(tamanhoFicheiro)) {
							aWriter.write(nomeFicheiro + ":" + tamanhoFicheiro);
							testado = true;
						}
					}
					aFile.close();
					aWriter.close();
				}
				//verificação ???
				testado = true;
				outStream.writeObject(testado);//Escreve que foi atestado 

/*************************************************************************************************************************************/

				while (testado) {
					String comando = (String) inStream.readObject();//Lê o comando
					String parametros = (String) inStream.readObject();//Lê os parametros
					String param[] = parametros.split(" ");

					switch (comando) {
            	    case "create": //////////CREATE////////////////////////////////////////////////////////////////////////////////////////////////////

						if (param.length == 1) {
							create(user, parametros, outStream);
						}
						else {
							outStream.writeObject("NOK Por favor inserir os parametros corretamente");
						}
            	        break;
            	    case "add": //////////ADD//////////////////////////////////////////////////////////////////////////////////////////

						if (param.length == 2) {
							add(user, parametros, outStream);
						}
						else {
							outStream.writeObject("NOK Por favor inserir os parametros corretamente");
						}
						break;
            	    case "rd": //////////RD////////////////////////////////////////////////////////////////////////////////////////////////////
						
						if (param.length == 1) {
							rd(user, parametros, user_dev_id, outStream);
						}
						else {
							outStream.writeObject("NOK Por favor inserir os parametros corretamente");
						}
            	        break;
            	    case "et": //////////ET////////////////////////////////////////////////////////////////////////////////////////////////////

						if (param.length == 1) {
							et(parametros, user_dev_id, outStream);
						}
						else {
							outStream.writeObject("NOK Por favor inserir os parametros corretamente");
						}
            	        break;
            	    case "ei": //////////EI////////////////////////////////////////////////////////////////////////////////////////////////////

						if (param.length == 1) {
							
						}
						else {
							outStream.writeObject("NOK Por favor inserir os parametros corretamente");
						}
						
            	        break;
            	    case "rt": //////////RT////////////////////////////////////////////////////////////////////////////////////////////////////
						
						if (param.length == 1) {
							rt(user, parametros, outStream);
						}
						else {
							outStream.writeObject("NOK Por favor inserir os parametros corretamente");
						}

            	        break;
            	    case "ri": //////////RI////////////////////////////////////////////////////////////////////////////////////////////////////

						if (param.length == 1) {
							ri(user, parametros, outStream);
						}
						else {
							outStream.writeObject("NOK Por favor inserir os parametros corretamente");
						}

            	    	break;
            		}
				}

/*************************************************************************************************************************************/
				devices_id.remove(user_dev_id);
				System.err.println(devices_id);
				fWriter.close();
				outStream.close();
				inStream.close();
					
				System.err.println("Cliente fechou");
				socket.close();

			} catch (IOException | NullPointerException | ClassNotFoundException e) {
				e.printStackTrace();
			}
		}


		private void create (String user, String parametros, ObjectOutputStream outStream) throws IOException{

			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);
			FileWriter dWriter = new FileWriter(dom, true);

			String domain = null;
			Boolean domainFounded = true;

			if (!dFile.hasNextLine()) {
				dWriter.write(parametros + ":" + user + "- - \n");
				outStream.writeObject("OK");
			}
			else {
				while (dFile.hasNextLine()) {
					domain = dFile.nextLine();
					domain = domain.substring(0, domain.indexOf(":"));
					
					if (domain.equals(parametros)) {
						domainFounded = true;
						break;
					}
					else {
						domainFounded = false;
					}
				}
				if (!domainFounded) {
					dWriter.write(parametros + ":" + user + "- - \n");
					outStream.writeObject("OK");
				}
				else {
					outStream.writeObject("NOK");
				}
			}
			dWriter.close();
			dFile.close();
		}

		private void add (String user, String parametros, ObjectOutputStream outStream) throws IOException{

			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String dUsers = null;
			String devices = null;

			String user_param = parametros.substring(0, parametros.indexOf(" "));
			String domain_param = parametros.substring(parametros.indexOf(" ")+1);

			String f = "Server/users.txt";
			File users = new File(f);
			Scanner sFile = new Scanner(users);

			Boolean userFounded = false;
			Boolean domainFounded = false;
			Boolean ownerFounded = false;

			while (sFile.hasNextLine()) {
				String user_pass_file = sFile.nextLine();
				String user_file = user_pass_file.substring(0, user_pass_file.indexOf(":"));

					if (user_file.equals(user_param)) {
						userFounded = true;
						break;
					}
			}
			sFile.close();

			if (!userFounded){
				outStream.writeObject("NOUSER # esse Utilizador não existe");
				dFile.close();
				return;
			}
			else if (!dFile.hasNextLine() && userFounded) {
				outStream.writeObject("NODM # esse domínio não existe");
				dFile.close();
				return;
			}
			else{
				while (dFile.hasNextLine()) {
					domain = dFile.nextLine();
					ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));							
					domain = domain.substring(0, domain.indexOf(":"));

					if (domain.equals(domain_param)){
						domainFounded = true;
						if (user.equals(ownerDomain)) {
							ownerFounded = true;
							break;
						}
						else {
							break;
						}
					}
				}
				dFile.close();
				if (!domainFounded) {
					outStream.writeObject("NODM # esse domínio não existe");
					return;
				}
				else if (!ownerFounded) {
					outStream.writeObject("NOPERM # sem permissões");
					return;
				}
				else if (userFounded && domainFounded && ownerFounded) {
					dFile = new Scanner(domains);

					StringBuffer s = new StringBuffer();

					while (dFile.hasNextLine()) {
						domain = dFile.nextLine();
						ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));
						dUsers = domain.substring(domain.indexOf("-")+1, domain.lastIndexOf('-'));
						devices = domain.substring(domain.lastIndexOf('-')+1);
						domain = domain.substring(0, domain.indexOf(":"));

						if (domain.contains(domain_param)) {
							s.append(domain + ":" + ownerDomain + "-" + dUsers + user_param + " -" + devices + "\n");
						}
						else {
							s.append(domain + ":" + ownerDomain + "-" + dUsers + "-" + devices + "\n");
						}
					}

					FileWriter d = new FileWriter(dom);
					d.write(s.toString());
					d.close();

					outStream.writeObject("OK");
					dFile.close();
				}
			}
		}

		private void rd (String user, String parametro, String user_dev_id, ObjectOutputStream outStream) throws IOException {

			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String dUsers = null;
			String devices = null;
			Boolean domainFounded = true;
			
			if (!dFile.hasNextLine()) {
				outStream.writeObject("NODM # esse domínio não existe");
				dFile.close();
				return;
			}			

			Boolean userFounded = false;
			
			while (dFile.hasNextLine()) {
				domain = dFile.nextLine();
				ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));
				dUsers = domain.substring(domain.indexOf("-")+1, domain.lastIndexOf('-'));
				domain = domain.substring(0, domain.indexOf(":"));

				if (domain.equals(parametro)){
					domainFounded = true;
					if (user.equals(ownerDomain) | dUsers.contains(user)) {
						userFounded = true;
						break;
					}
					else {
						break;
					}
				}
			}
			dFile.close();
			if (!domainFounded) {
				outStream.writeObject("NODM # esse domínio não existe");
				return;
			}
			else if (!userFounded) {
				outStream.writeObject("NOPERM # sem permissões");
				return;
			}
			else if (userFounded && domainFounded ) {
				dFile = new Scanner(domains);

				StringBuffer s = new StringBuffer();

				while (dFile.hasNextLine()) {
					domain = dFile.nextLine();
					ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));
					dUsers = domain.substring(domain.indexOf("-")+1, domain.lastIndexOf('-'));
					devices = domain.substring(domain.lastIndexOf('-')+1);
					domain = domain.substring(0, domain.indexOf(":"));
					
					if (domain.contains(parametro)) {
						s.append(domain + ":" + ownerDomain + "-" + dUsers + "-" + devices + user_dev_id + ", \n");
					}
					else {
						s.append(domain + ":" + ownerDomain + "-" + dUsers + "-" + devices + "\n");
					}
				}
									
				FileWriter d = new FileWriter(dom);
				d.write(s.toString());
				d.close();
	
				dFile.close();
				outStream.writeObject("OK");
			}
			
		}

		private void et (String parametro, String user_dev_id, ObjectOutputStream outStream) throws IOException {
			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String line = null;
			String domain = null;
			String devices = null;
			String[] users = null;

			StringBuffer s = new StringBuffer();

			if (!dFile.hasNextLine()) {
				outStream.writeObject("NODM # não existem dominios");
				dFile.close();
				return;
			}

			while (dFile.hasNextLine()) {
				line = dFile.nextLine();
				domain = line.substring(0, line.lastIndexOf('-') + 2);
				if (line.contains(user_dev_id)) {
					devices = line.substring(domain.lastIndexOf('-')+2);
					users = devices.split(" ");
					StringBuilder sb = new StringBuilder();
					for (String user : users) {
						if (user.contains(user_dev_id)) {
							sb.append(user_dev_id + "," + parametro + " ");
						}
						else {
							sb.append(user + " ");
						}
					}

					devices = sb.toString();

					s.append(domain + devices + "\n");
				}
				else {
					s.append(line + "\n");
				}
				
			}

			FileWriter d = new FileWriter(dom);
			d.write(s.toString());
			d.close();

			dFile.close();
			outStream.writeObject("OK");
		}

		private void ei (String parametro, String image, ObjectOutputStream outStream) throws IOException {
			// ir ao files, e o utilizador tem o nome da pasta onde se poe a imagem
			//not sure acerca de tudo isto mas nao sei o que dar se ele nao tiver a imagem
			//ou como obter a imagem
			//ainda nao chamei a funcao nos cases
			//falta o nok
			String dom = "Server";
			try{
				File ficheiro = new File(image);
				BufferedImage imagem = ImageIO.read(ficheiro);


				File destino = new File(dom, ficheiro.getName());
				ImageIO.write(imagem, "jpg", destino);
				outStream.writeObject("OK");
			}catch(Exception e){
				e.printStackTrace();
			}
				
			
		}

		private void rt (String user, String parametro, ObjectOutputStream outStream) throws IOException {
			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String dUsers = null;
			String devices = null;

			Boolean domainFounded = true;
			Boolean userFounded = false;
			
			if (!dFile.hasNextLine()) {
				outStream.writeObject("NODM # esse domínio não existe");
				dFile.close();
				return;
			}
			else {
				while (dFile.hasNextLine()) {
					domain = dFile.nextLine();
					ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));
					dUsers = domain.substring(domain.indexOf("-")+1, domain.lastIndexOf('-'));						
					domain = domain.substring(0, domain.indexOf(":"));
				
					if (domain.equals(parametro)){
						domainFounded = true;
						if (user.equals(ownerDomain) | dUsers.contains(user + " ")){
							userFounded = true;
							break;
						}
						else {
							break;
						}
					}
				}
				dFile.close();
				if (!domainFounded) {
					outStream.writeObject(false); //validate
					outStream.writeObject("NODM # esse domínio não existe");
					return;
				}
				else if (!userFounded) {
					outStream.writeObject(false); //validate
					outStream.writeObject("NOPERM # sem permissões");
					return;
				}
				else if (userFounded && domainFounded ) {
					dFile = new Scanner(domains);
				
					StringBuffer s = new StringBuffer();
				
					while (dFile.hasNextLine()) {
						domain = dFile.nextLine();
						devices = domain.substring(domain.lastIndexOf('-')+1);
						domain = domain.substring(0, domain.indexOf(":"));
					
						String[] devs = devices.split(" ");
						StringBuilder sb = new StringBuilder();
						if (domain.equals(parametro)) {
							for (String dev : devs) {
								if (dev.length() != dev.indexOf(",")+1) {
									sb.append(dev + " ");
								}
							}
							s.append(domain + ": " + sb.toString() + "\n");

						}
					}
					dFile.close();
					String temperaturas = "Server/files/temps.txt";
					File temps = new File(temperaturas);
					FileWriter t = new FileWriter(temperaturas);
					if (s.toString().substring(s.toString().indexOf(":")).length() == 3) {
						t.write("");
					}
					else {
						t.write(s.toString());
					}
					t.close();
				
					if (temps.length() == 0) {
						outStream.writeObject(false); //validate
						outStream.writeObject("NODATA # não existem dispositivos com temperaturas neste dominio");
					}
					else {
						outStream.writeObject(true); //validate
						outStream.writeInt(temperaturas.length());

						FileInputStream fileInputStream = new FileInputStream(temperaturas);

						byte[] buffer = new byte[4*1024];
						int bytesRead;

						while ((bytesRead = fileInputStream.read(buffer)) != -1) {
							outStream.write(buffer, 0, bytesRead);
						}
						fileInputStream.close();

						outStream.writeObject("OK");
					}
				}
			}
		}

		private void ri (String user, String parametro, ObjectOutputStream outStream) throws IOException {
			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String devices = null;

			Boolean domainFounded = true;
			Boolean ownerFounded = false;
			
			if (!dFile.hasNextLine()) {
				outStream.writeObject("NODM # esse domínio não existe");
				dFile.close();
				return;
			}
			else {
				while (dFile.hasNextLine()) {
					domain = dFile.nextLine();
					ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));							
					domain = domain.substring(0, domain.indexOf(":"));
				
					if (domain.equals(parametro)){
						domainFounded = true;
						if (user.equals(ownerDomain)) {
							ownerFounded = true;
							break;
						}
						else {
							break;
						}
					}
				}
				dFile.close();
				if (!domainFounded) {
					outStream.writeObject(false); //validate
					outStream.writeObject("NODM # esse domínio não existe");
					return;
				}
				else if (!ownerFounded) {
					outStream.writeObject(false); //validate
					outStream.writeObject("NOPERM # sem permissões");
					return;
				}
				else if (ownerFounded && domainFounded ) {
					outStream.writeObject(true); //validate
					dFile = new Scanner(domains);
				
					StringBuffer s = new StringBuffer();
				
					while (dFile.hasNextLine()) {
						domain = dFile.nextLine();
						ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));
						devices = domain.substring(domain.lastIndexOf('-')+1);
						domain = domain.substring(0, domain.indexOf(":"));
					
						String[] devs = devices.split(" ");
						StringBuilder sb = new StringBuilder();
						if (domain.equals(parametro)) {
							for (String dev : devs) {
								if (dev.length() != dev.indexOf(",")) {
									sb.append(dev + " ");
								}
							}
							s.append(domain + ":" + sb.toString() + "\n");
						}
					}
					dFile.close();
				
					String temperaturas = "Server/files/temps.txt";
					File temps = new File(temperaturas);
					FileWriter t = new FileWriter(temperaturas);
					t.write(s.toString());
					t.close();
				
					if (temps.length() == 0) {
						outStream.writeObject(false); //validate
						outStream.writeObject("NODATA # não existem dispositivos com temperaturas neste dominio");
					}
					else {
						outStream.writeInt(temperaturas.length());

						FileInputStream fileInputStream = new FileInputStream(temperaturas);

						byte[] buffer = new byte[4*1024];
						int bytesRead;

						while ((bytesRead = fileInputStream.read(buffer)) != -1) {
							outStream.write(buffer, 0, bytesRead);
						}

						fileInputStream.close();
						outStream.writeObject("OK");
					}
				}
			}
		}
		
	}
}