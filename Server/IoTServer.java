package Server;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.URL;
import java.security.InvalidKeyException;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.SignatureException;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Scanner;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;


//Servidor myServer

public class IoTServer{

	private static ArrayList<String> devices_id;
	private static int port;
	private static String passCypher;
	private static String keyStorePath;
	private static String keyStorePassword;
	private static String twoFA_APIKey;



	public static void main(String[] args) {
		port = Integer.parseInt(args[0]);
		passCypher = args[1];
		keyStorePath = args[2];
		keyStorePassword = args[3];
		twoFA_APIKey = args[4];

		System.out.println("servidor: main");
		IoTServer server = new IoTServer();
		devices_id = new ArrayList<>();
		server.startServer();
	}

	public void startServer (){
		SSLServerSocket sSoc;
        
		try {
			// Configura o keystore para o servidor
            KeyStore keyStore = KeyStore.getInstance("JCEKS");
            FileInputStream kfile = new FileInputStream(keyStorePath);
            keyStore.load(kfile, keyStorePassword.toCharArray());

            // Configura o gerenciador de chaves para o SSLContext
            KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keyManagerFactory.init(keyStore, keyStorePassword.toCharArray());

            // Configura o contexto SSL
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(keyManagerFactory.getKeyManagers(), null, null);

            // Cria o servidor SSLSocket
            SSLServerSocketFactory serverSocketFactory = sslContext.getServerSocketFactory();
            sSoc = (SSLServerSocket) serverSocketFactory.createServerSocket(12345);

            System.out.println("Server started. Waiting for clients...");
			
			while(true) {
				
				SSLSocket inSoc = (SSLSocket) sSoc.accept();
				ServerThread newServerThread = new ServerThread(inSoc);
				newServerThread.start();
		    }

		} catch (IOException | NoSuchAlgorithmException | KeyStoreException | CertificateException | UnrecoverableKeyException | KeyManagementException e) {
			System.err.println(e.getMessage());
			System.exit(-1);
		}
		    
	}
		//sSoc.close();



	//Threads utilizadas para comunicacao com os clientes
	class ServerThread extends Thread {

		private SSLSocket socket = null;

		ServerThread(SSLSocket inSoc) {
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
					fWriter.close();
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
								outStream.writeObject("OK-USER # Utilizador autenticado"); //autentication
								outStream.writeObject(true); //correcPass
								userFound = true;
								break;
							}
							else {
								while (!correctPass) {
									outStream.writeObject("WRONG-PWD # Password Incorreta"); //autentication
									outStream.writeObject(false); //correctPass
									passwd = (String)inStream.readObject();//Lê a pass outra vez
									if (passwd.equals(pass_file)) {
										outStream.writeObject("OK-USER # Utilizador autenticado"); //autentication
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
					outStream.writeObject("OK-NEW-USER # Novo User Registado."); //autentication
					outStream.writeObject(true); //correcPass
					fWriter.write(user_pass + "\n");
					fWriter.close();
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

				try {
					while (testado) {
						String comando = (String) inStream.readObject();//Lê o comando
						String parametros = (String) inStream.readObject();//Lê os parametros
						String[] param = parametros.split(" ");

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
								ei(user_dev_id, parametros, outStream, inStream);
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
				} catch (SocketException e) {
					devices_id.remove(user_dev_id);
					System.err.println(devices_id);
					fWriter.close();
					outStream.close();
					inStream.close();

					System.err.println("Cliente fechou");
					socket.close();
				}

/*************************************************************************************************************************************/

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
			Boolean domainFounded = false;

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
			Boolean domainFounded = false;
			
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

		private void ei (String user_dev_id, String parametro, ObjectOutputStream outStream, ObjectInputStream inStream) throws IOException, ClassNotFoundException {	
			String user_param = user_dev_id.substring(0, user_dev_id.indexOf(":"));
			String id_param = user_dev_id.substring(user_dev_id.indexOf(":")+1);
			String newParam = user_param+id_param;

			File imageDir = new File("Server/files/" + newParam);

			imageDir.mkdirs();
			File image = new File("Server/files/"+newParam+"/"+parametro);
			BufferedImage imagem = ImageIO.read(inStream);
            ImageIO.write(imagem, "jpg", image);
            System.err.print(inStream.readObject()); //força a leitura da imagem a terminar
			outStream.writeObject("OK");
		}

		private void rt (String user, String parametro, ObjectOutputStream outStream) throws IOException {
			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String dUsers = null;
			String devices = null;

			Boolean domainFounded = false;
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
			String dUsers = null;
			String user_param = null;
			String id_param = null;
			String newParam = null;

			Boolean userFounded = false;
			Boolean deviceFounded = false;
			Boolean dataFounded = false;
			
			while (dFile.hasNextLine()) {
				domain = dFile.nextLine();
				ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));
				dUsers = domain.substring(domain.indexOf("-")+1, domain.lastIndexOf('-'));
				devices = domain.substring(domain.lastIndexOf('-')+1);
				domain = domain.substring(0, domain.indexOf(":"));
			

				if (user.equals(ownerDomain) | dUsers.contains(user + " ")){
					userFounded = true;
					if (devices.contains(parametro)) {
						deviceFounded = true;
						user_param = parametro.substring(0, parametro.indexOf(":"));
						id_param = parametro.substring(parametro.indexOf(":")+1);
						newParam = user_param+id_param;

						File imageDir = new File("Server/files");
						String[] flist = imageDir.list();
						if (flist == null) { 
							System.out.println("Empty directory."); 
							break;
						}
						else {
							for (int i = 0; i < flist.length; i++) { 
								String filename = flist[i]; 
								if (filename.equals(newParam)) { 
									System.out.println(filename + " found"); 
									dataFounded = true;
									break;
								} 
							}
							break;
						}
					}
				}
				else {
					break;
				}
			}
			dFile.close();

			if (!userFounded) {
				outStream.writeObject("NOPERM # sem permissões");
				return;
			}
			else if (!deviceFounded) {
				outStream.writeObject("NOID # esse device id não existe");
				return;
			}
			else if (!dataFounded) {
				outStream.writeObject(" NODATA # esse device id não publicou dados");
			}
			else if (userFounded && deviceFounded && dataFounded) {
				
				File imageFile = new File("Server/files/" + newParam);
				String[] list = imageFile.list();
				File image = new File("Server/files/" + newParam + "/" + list[0]);
				
				outStream.writeLong(image.length());
				outStream.writeObject("OK");
				outStream.writeObject(list[0]);//nome do ficheiro

				BufferedImage imagem = ImageIO.read(image);
				ImageIO.write(imagem, "jpg", outStream);
				outStream.writeObject("");
			
				//FileInputStream fileInputStream = new FileInputStream(image);
			
				//byte[] buffer = new byte[4*1024];
				//int bytesRead;
			//
				//while ((bytesRead = fileInputStream.read(buffer)) != -1) {
				//	outStream.write(buffer, 0, bytesRead);
				//}
			
				//fileInputStream.close();
			}
		}
		
	}

	public static long nonceGen() {
		// Criar um SecureRandom para gerar bytes aleatórios
        SecureRandom secureRandom = new SecureRandom();

        // Criar um array de bytes para armazenar o nonce de 8 bytes
        byte[] nonceBytes = new byte[8];

        // Preencher o array de bytes com valores aleatórios
        secureRandom.nextBytes(nonceBytes);

        // Converter os bytes para um long
        return bytesToLong(nonceBytes);
	}

	// Método para converter bytes para um long
    private static long bytesToLong(byte[] bytes) {
        long result = 0;
        for (int i = 0; i < bytes.length; i++) {
            result <<= 8;
            result |= (bytes[i] & 0xFF);
        }
        return result;
    }

	public static void isNotRegistered (long nonceSended, ObjectInputStream inStream, ObjectOutputStream outStream) throws ClassNotFoundException, IOException, SignatureException, InvalidKeyException, NoSuchAlgorithmException {
		long nonceReceived = (long) inStream.readObject();
		if (nonceReceived != nonceSended) { 
			outStream.writeObject("O registo e a autenticação não foram bem-sucedidos.");
			return;
		}
		Certificate cert = (Certificate) inStream.readObject();
		PublicKey pk = cert.getPublicKey();
		byte[] signature = (byte[]) inStream.readObject();
		byte [] n = longToBytes(nonceReceived);
		Signature s = Signature.getInstance("MD5withRSA");
		s.initVerify(pk);
		s.update(n);
		if (s.verify(signature)) {
			outStream.writeObject("Codigo de autenticacao enviado para o seu mail");
		}
		else {
			outStream.writeObject("A autenticado nao foi bem sucedida");
		}
	}

	public static void isRegistered (long nonce, ObjectInputStream inStream, ObjectOutputStream outStream, PublicKey pk) throws ClassNotFoundException, IOException, NoSuchAlgorithmException, InvalidKeyException, SignatureException {
		byte[] signature = (byte[])inStream.readObject();
		byte [] n = longToBytes(nonce);
		Signature s = Signature.getInstance("MD5withRSA");
		s.initVerify(pk);
		s.update(n);
		if (s.verify(signature)) {
			outStream.writeObject("Codigo de autenticacao enviado para o seu mail");
		}
		else {
			outStream.writeObject("A autenticado nao foi bem sucedida");
		}
	}

	/**
     * Transforma um long para um array de bytes
     * @param numeroLong
     * @return
     */
    public static byte[] longToBytes(long numeroLong) {
        byte[] byteArray = new byte[Long.BYTES];
        for (int i = 0; i < Long.BYTES; i++) {
            byteArray[i] = (byte) (numeroLong >> (i * 8));
        }
        return byteArray;
    }

	/**
	 * Envio do código C2FA para o email o utilizador
	 * @param user_id
	 * @param inStream
	 * @param outStream
	 * @throws IOException
	 * @throws ClassNotFoundException
	 */
	public static void twoFARegist(String user_id, ObjectInputStream inStream, ObjectOutputStream outStream) throws IOException, ClassNotFoundException {
		SecureRandom sr = new SecureRandom();
		int c2FA = sr.nextInt();
		URL url = new URL("https://lmpinto.eu.pythonanywhere.com/2FA?e=" + user_id +"@alunos.ciencias.ulisboa.pt&c=" + c2FA + "&a=JGWuHN93BuM4N3g7Q7xs");
		HttpURLConnection con = (HttpURLConnection) url.openConnection();
		con.setRequestMethod("GET");
		int responseCode = con.getResponseCode();
 		System.out.println("Response Code: " + responseCode);
		con.disconnect();

		int c2FAReceived = (int) inStream.readObject();
		if (c2FA == c2FAReceived) {
			outStream.writeObject("Codigo de autenticacao enviado para o seu email");
		}
		else {
			outStream.writeObject("Codigo errado");
		}
	}

}