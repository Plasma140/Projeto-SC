package Server;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketException;
import java.net.URL;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.SignatureException;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.InvalidKeySpecException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PBEParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ServerSocketFactory;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.net.ssl.SSLSocket;


//Servidor myServer

public class IoTServer{

	private static ArrayList<String> devices_id;
	private static int port;
	private static String passCypher;
	private static String keyStorePath;
	private static String keyStorePassword;
	private static String twoFA_APIKey;
	private static KeyStore keyStore;
	private static Map<String, ObjectOutputStream> clients;



	public static void main(String[] args) {
		port = Integer.parseInt(args[0]);
		passCypher = args[1];
		keyStorePath = "Server/stores/" + args[2];
		keyStorePassword = args[3];
		twoFA_APIKey = args[4];
		clients = new HashMap<>();

		System.out.println("servidor: main");
		IoTServer server = new IoTServer();
		devices_id = new ArrayList<>();
		server.startServer();
	}

	public void startServer (){
		SSLServerSocket sSoc;
        
		try {
			// Configura o keystore para o servidor
            keyStore = KeyStore.getInstance("JCEKS");
            FileInputStream kfile = new FileInputStream(keyStorePath);
            keyStore.load(kfile, null);

			System.setProperty("javax.net.ssl.keyStoreType", "JCEKS");
            System.setProperty("javax.net.ssl.keyStore", keyStorePath);
            System.setProperty("javax.net.ssl.keyStorePassword", keyStorePassword);	

            // Configura o gerenciador de chaves para o SSLContext
            //KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            //keyManagerFactory.init(keyStore, keyStorePassword.toCharArray());

            // Configura o contexto SSL
            //SSLContext sslContext = SSLContext.getInstance("TLS");
            //sslContext.init(keyManagerFactory.getKeyManagers(), null, null);

            // Cria o servidor SSLSocket
            ServerSocketFactory serverSocketFactory = SSLServerSocketFactory.getDefault();
            sSoc = (SSLServerSocket) serverSocketFactory.createServerSocket(port);

            System.out.println("Server started. Waiting for clients...");
			
			while(true) {
				
				SSLSocket inSoc = (SSLSocket) sSoc.accept();
				ServerThread newServerThread = new ServerThread(inSoc);
				newServerThread.start();
		    }

		} catch (IOException | NoSuchAlgorithmException | KeyStoreException | CertificateException e) {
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

				File s = new File("Server/stores/salt.txt");
                Scanner scs = new Scanner(s);
				File itt = new File("Server/stores/ite.txt");
                Scanner sit = new Scanner(itt);
				File ivv = new File("Server/stores/iv.txt");
                Scanner siv = new Scanner(ivv);
                int iterations = 500;
                byte[] salt = new byte[8];
				byte[] iv = new byte[16];
                if (!scs.hasNextLine() && !sit.hasNextLine() && !siv.hasNextLine()) {
                    SecureRandom rand = new SecureRandom();
                    rand.nextBytes(salt);
                    iterations = rand.nextInt(500, 1000);
					rand.nextBytes(iv);
                    writeSaltAndIterationsToFile(salt, iterations, iv);
                }
                else {
                    List<Object> a = readSaltAndIterationsFromFile();
					int y = 0;
					for (Object obj : a) {
						System.out.println(obj.getClass());
						if (obj instanceof byte[] && y== 0) {
							salt = (byte[]) obj;
							y++;
						}
						else if (obj instanceof byte[] && y== 2) {
							iv = (byte[]) obj;
						}
						else if (y==1){
							iterations = Integer.parseInt(obj.toString());
							y++;
						}
					}
                    //salt = satlAndIte[0].getBytes();
                    //iterations = Integer.parseInt(satlAndIte[1]);
					//iv = satlAndIte[2].getBytes();
					System.out.println(iv.length);
                }
				
				//byte[] salt = { (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
				// Generate a SecretKey based on the password
				PBEKeySpec keySpec = new PBEKeySpec(passCypher.toCharArray(), salt, iterations); // pass, salt, iterations
				SecretKeyFactory kf = SecretKeyFactory.getInstance("PBEWithHmacSHA256AndAES_128");
				SecretKey key = kf.generateSecret(keySpec);
				//keyStore.setKeyEntry("serversecKey", key, passCypher.toCharArray(), null);
				//FileOutputStream fos = new FileOutputStream(keyStorePath);
				//keyStore.store(fos, keyStorePassword.toCharArray());
				//fos.close();
				//encriptUserFile(key, "Server/users.txt", passCypher, iv, salt, iterations);
				System.out.println("Chave Secreta Criada");

				String user = null;
				//String passwd = null;
				//String user_pass = null;
				//Boolean correctPass = false;
				//Boolean userFound = false;
				String dev_id = null;

				String f = "Server/users.txt";
				File users = new File(f);
				Scanner sFile = new Scanner(users);
				FileWriter fWriter = new FileWriter(f, true);

				user = (String)inStream.readObject();//Lê o user
				System.out.println(iv.length +" "+ salt.length +" "+ iterations);
				boolean userExist = verifyUser(user, key, "Server/users.txt", passCypher, iv, salt, iterations);
				outStream.writeObject(userExist);
				long nonce = nonceGen();
				outStream.writeObject(nonce);
				if (!userExist) {
					System.out.println("isNotRegistered");
					isNotRegistered(user, nonce, inStream, outStream, fWriter);
					encriptUserFile(key, "Server/users.txt", passCypher, iv, salt, iterations);
				}
				else {
					System.out.println("isRegistered");
					// Carrega o certificado de um arquivo
					FileInputStream fis = new FileInputStream("Server/stores/" + user + ".cer");
					CertificateFactory cf = CertificateFactory.getInstance("X.509");
					X509Certificate cert = (X509Certificate) cf.generateCertificate(fis);
					isRegistered(nonce, inStream, outStream, cert.getPublicKey());
					encriptUserFile(key, "Server/users.txt", passCypher, iv, salt, iterations);
				}
				//passwd = (String)inStream.readObject();//Lê a pass
				//user_pass = user + ":" + passwd;

				twoFARegist(user, inStream, outStream);

				System.out.println("thread: depois ser autenticado");
				
				//if(!sFile.hasNextLine()) {
				//	outStream.writeObject("Novo User Registado."); //autentication
				//	outStream.writeObject("Username nao encontrado.\n"); //fromServer
				//	outStream.writeObject(true); //correcPass
				//	userFound = true;
				//	fWriter.write(user_pass + "\n");
				//	fWriter.close();
				//}
				//else {
				//	while(sFile.hasNextLine()) {
				//		String user_pass_file = sFile.nextLine();
				//		int index = user_pass_file.indexOf(":");
				//		String user_file = user_pass_file.substring(0, index);
				//		String pass_file = user_pass_file.substring(index + 1);
				//		
				//		if (user.equals(user_file)) {
				//			outStream.writeObject("Username correto\n"); //fromServer
				//			if(passwd.equals(pass_file)) {
				//				outStream.writeObject("OK-USER # Utilizador autenticado"); //autentication
				//				outStream.writeObject(true); //correcPass
				//				userFound = true;
				//				break;
				//			}
				//			else {
				//				while (!correctPass) {
				//					outStream.writeObject("WRONG-PWD # Password Incorreta"); //autentication
				//					outStream.writeObject(false); //correctPass
				//					passwd = (String)inStream.readObject();//Lê a pass outra vez
				//					if (passwd.equals(pass_file)) {
				//						outStream.writeObject("OK-USER # Utilizador autenticado"); //autentication
				//						outStream.writeObject(true); //correcPass
				//						correctPass = true;
				//						userFound = true;
				//						break;
				//					}
				//				}
				//			}
				//		}
				//	}
				//}
				//if (!userFound) {
				//	outStream.writeObject("Username nao encontrado.\n"); //fromServer
				//	outStream.writeObject("OK-NEW-USER # Novo User Registado."); //autentication
				//	outStream.writeObject(true); //correcPass
				//	fWriter.write(user_pass + "\n");
				//	fWriter.close();
				//}
				sFile.close();
/*************************************************************************************************************************************/
				System.err.println("device_id");
				dev_id = (String)inStream.readObject();//Lê o dev_id
				String user_dev_id = user + ":" + dev_id;
				if(devices_id.contains(user_dev_id)){
					outStream.writeObject(false);
				}
				else {
					outStream.writeObject(true);//Escreve que o dev_id não existe
					devices_id.add(user_dev_id);
					long nonce2 = nonceGen();
					outStream.writeObject(nonce2);
					byte[] calculatedHash = (byte[])inStream.readObject();
					atestar(nonce2, inStream, calculatedHash, outStream);
				}

				clients.put(user, outStream);
/*************************************************************************************************************************************/

				//String tamanhoFicheiro = (String) inStream.readObject();//Lê o tamanho do ficheiro
				//String nomeFicheiro = (String) inStream.readObject();//Lê o nome do ficheiro
				//Boolean testado = false;
				//if (!aFile.hasNextLine()) {
				//	aWriter.write(nomeFicheiro + ":" + tamanhoFicheiro);
				//	testado = true;
				//}
				//else {
				//	while (aFile.hasNextLine()) {
				//		String line = aFile.nextLine();
				//		String nomeF = line.substring(0, line.indexOf(":"));
				//		String tamanhoF = line.substring(line.indexOf(":") + 1, line.length());
				//		if (nomeF.equals(nomeFicheiro) && tamanhoF.equals(tamanhoFicheiro)) {
				//			aWriter.write(nomeFicheiro + ":" + tamanhoFicheiro);
				//			testado = true;
				//		}
				//	}
				//	aFile.close();
				//	aWriter.close();
				//}
				////verificação ???
				//testado = true;
				//outStream.writeObject(testado);//Escreve que foi atestado 

/*************************************************************************************************************************************/

				try {
					while (true) {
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

							if (param.length == 3) {
								decryptUserFile(key, "Server/users.txt", passCypher, iv, salt, iterations);
								add(user, parametros, outStream, inStream);
								encriptUserFile(key, "Server/users.txt", passCypher, iv, salt, iterations);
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
								et(parametros, user_dev_id, outStream, inStream);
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
								rt(user, parametros, outStream, inStream);
							}
							else {
								outStream.writeObject("NOK Por favor inserir os parametros corretamente");
							}

            		        break;
            		    case "ri": //////////RI////////////////////////////////////////////////////////////////////////////////////////////////////

							if (param.length == 1) {
								ri(user, parametros, outStream, inStream);
							}
							else {
								outStream.writeObject("NOK Por favor inserir os parametros corretamente");
							}

            		    	break;
						case "mydomains":
							if (param.length == 1) {
								myDomains(parametros, outStream);
							}
							else {
								outStream.writeObject("NOK Por favor inserir os parametros corretamente");
							}
							break;
						default:
							outStream.writeObject("NOK # Introduzir comando corretamente");
            			}
					}
				} catch (SocketException e) {
					clients.remove(user, outStream);
					devices_id.remove(user_dev_id);
					fWriter.close();
					outStream.close();
					inStream.close();

					System.err.println("Cliente fechou");
					socket.close();
				}

/*************************************************************************************************************************************/

			} catch (Exception e) {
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

		private void add (String user, String parametros, ObjectOutputStream outStream, ObjectInputStream inputStream) throws IOException, CertificateException, ClassNotFoundException, KeyStoreException, NoSuchAlgorithmException{

			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String dUsers = null;
			String devices = null;
			String[] passw = parametros.split("\\s+");
			String domainOfOwner = null;

			String user_param = parametros.substring(0, parametros.indexOf(" "));
			String domain_param = parametros.substring(parametros.indexOf(" ")+1, parametros.lastIndexOf(" "));
			String domain_pass = passw[2];

			String f = "Server/users.txt";
			File users = new File(f);
			Scanner sFile = new Scanner(users);

			Boolean chave_dom = false;
			Boolean userFounded = false;
			Boolean domainFounded = false;
			Boolean ownerFounded = false;

			String cert_file = null;
			

			while (sFile.hasNextLine()) {
				String user_pass_file = sFile.nextLine();
				String user_file = user_pass_file.substring(0, user_pass_file.indexOf(":"));
				cert_file = user_pass_file.substring(user_pass_file.indexOf(":")+1);

					if (user_file.equals(user_param)) {
						userFounded = true;
						break;
					}
			}
			sFile.close();

			if (!userFounded){
				outStream.writeObject(false);//validate
				outStream.writeObject("NOUSER # esse Utilizador não existe");
				dFile.close();
				return;
			}
			else if (!dFile.hasNextLine() && userFounded) {
				outStream.writeObject(false);//validate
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
							domainOfOwner = domain;
							if(domain_pass.equals(null)) {// tem de ser trocado para como se ver chaves de dominio cifradas com chave de utilizadores 
								chave_dom = true;
								break;
							}
						}
						else {
							break;
						}
					}
				}
				dFile.close();
				if (!domainFounded) {
					outStream.writeObject(false);//validate
					outStream.writeObject("NODM # esse domínio não existe");
					return;
				}
				else if (!ownerFounded) {
					outStream.writeObject(false);//validate
					outStream.writeObject("NOPERM # sem permissões");
					return;
				}
				else if (userFounded && domainFounded && ownerFounded) {
					outStream.writeObject(true);//validate
					outStream.writeObject(domainOfOwner);//domain
					//File certF = new File(cert_file);
					//Certificate cert = loadCertificate(certF);
					//PublicKey pk = cert.getPublicKey();
					//outStream.writeObject(pk);//Envia chave publica
					byte[] cypherDomKey = (byte[])inputStream.readObject();//Recebe chave de dominio cifrada
					//String se = Base64.getEncoder().encodeToString(cypherDomKey);

					//SecretKey secretKey = new SecretKeySpec(cypherDomKey, "AES");
					//keyStore.setKeyEntry(domain_param + user_param, (SecretKey)secretKey, user_param.toCharArray(), null);
					FileOutputStream o = new FileOutputStream("Server/stores/dom_"+domain_param + user_param+"_Key.txt");
					o.write(cypherDomKey);
					o.close();
					//keyStore.store(o, keyStorePassword.toCharArray());
					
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

		private void et (String parametro, String user_dev_id, ObjectOutputStream outStream, ObjectInputStream inStream) throws IOException, ClassNotFoundException, KeyStoreException, UnrecoverableKeyException, NoSuchAlgorithmException {
			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String line = null;
			String domain = null;
			//String devices = null;
			//String[] users = null;

			String user = user_dev_id.substring(0, user_dev_id.indexOf(":"));

			if (!dFile.hasNextLine()) {
				outStream.writeObject(false); //validate
				outStream.writeObject("NODM # não existem dominios");
				dFile.close();
				return;
			}
			
			outStream.writeObject(true); //validate

			List<String> domainsToSend = new ArrayList<>();

			while (dFile.hasNextLine()) {
				line = dFile.nextLine();
				domain = line.substring(0, line.indexOf(':'));
				if (line.contains(user_dev_id)) {
					domainsToSend.add(domain);
				}
				//if (line.contains(user_dev_id)) {
				//	devices = line.substring(domain.lastIndexOf('-')+2);
				//	users = devices.split(" ");
				//	StringBuilder sb = new StringBuilder();
				//	for (String user : users) {
				//		if (user.contains(user_dev_id)) {
				//			sb.append(user_dev_id + "," + parametro + " ");
				//		}
				//		else {
				//			sb.append(user + " ");
				//		}
				//	}
				//
				//	devices = sb.toString();
				//
				//	s.append(domain + devices + "\n");
				//}
				//else {
				//	s.append(line + "\n");
				//}
			}
			dFile.close();

			outStream.writeObject(domainsToSend.size());//numero de dominios a que pertence
			for (String domainToSend : domainsToSend) {
				outStream.writeObject(domainToSend);//dominios a que pertence
				System.out.println("outStream.writeObject(domainToSend)");
			}

			int domainWithoutKey = (int)inStream.readObject();//numero de dominios a que pertence mas nao tem a chave
			for (int i = 0; i < domainWithoutKey; i++) {
				String domainReceived = (String)inStream.readObject();//dominio que ainda nao possui a chave
				//if (keyStore.containsAlias(domainReceived+user)) { VERIFICAR SE É OWNER
				String domrec = "Server/stores/dom_"+domainReceived+user+"_Key.txt";
				File f = new File(domrec);
				if (f.exists()) {
					FileInputStream fis = new FileInputStream(f);
					byte[] encyptedKey = fis.readAllBytes();
					fis.close();
					//SecretKey encyptedKey = (SecretKey) keyStore.getKey(domainReceived+user, user.toCharArray());
					outStream.writeObject(encyptedKey);//chave cifrada
					System.out.println("f.exists()");
				}
				//}
			}

			String user_param = user_dev_id.substring(0, user_dev_id.indexOf(":"));
			String id_param = user_dev_id.substring(user_dev_id.indexOf(":")+1);
			String newParam = user_param+id_param;
			for (int i = 0; i < domainsToSend.size(); i++) {
				String domainToGetKey = (String)inStream.readObject();//dominio
				byte[] tempsCifradas = (byte[]) inStream.readObject();//temperaturas cifradas
				File f = new File("Server/files/"+domainToGetKey+"/"+newParam);
				f.mkdirs();

				File ff = new File("Server/files/"+domainToGetKey+"/"+newParam+"/temps.txt");
				FileOutputStream fos = new FileOutputStream(ff);
				fos.write(tempsCifradas);
				fos.close();
				System.out.println("sssssssssssssssssssss");
			}

			//FileWriter d = new FileWriter(dom);
			//d.write(s.toString());
			//d.close();

			outStream.writeObject("OK");
		}

		private void ei (String user_dev_id, String parametro, ObjectOutputStream outStream, ObjectInputStream inStream) throws IOException, ClassNotFoundException, UnrecoverableKeyException, KeyStoreException, NoSuchAlgorithmException {	

			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String line = null;
			String domain = null;

			String user = user_dev_id.substring(0, user_dev_id.indexOf(":"));

			List<String> domainsToSend = new ArrayList<>();

			while (dFile.hasNextLine()) {
				line = dFile.nextLine();
				domain = line.substring(0, line.indexOf(':'));
				if (line.contains(user_dev_id)) {
					domainsToSend.add(domain);
				}
			}
			dFile.close();

			outStream.writeObject(domainsToSend.size());//numero de dominios a que pertence
			for (String domainToSend : domainsToSend) {
				outStream.writeObject(domainToSend);//dominios a que pertence
			}

			int domainWithoutKey = (int)inStream.readObject();//numero de dominios a que pertence mas nao tem a chave
			for (int i = 0; i < domainWithoutKey; i++) {
				String domainReceived = (String)inStream.readObject();//dominio que ainda nao possui a chave
				//if (keyStore.containsAlias(domainReceived+user)) {
				String domrec = "Server/stores/dom_"+domainReceived+user+"_Key.txt";
				File f = new File(domrec);
				if (f.exists()) {
					FileInputStream fis = new FileInputStream("Server/stores/dom_"+domainReceived+user+"_Key.txt");
					byte[] encyptedKey = fis.readAllBytes();
					fis.read(encyptedKey);
					fis.close();
					//SecretKey encyptedKey = (SecretKey) keyStore.getKey(domainReceived+user, user.toCharArray());
					outStream.writeObject(encyptedKey);//chave cifrada
				}
				//}
			}

			String user_param = user_dev_id.substring(0, user_dev_id.indexOf(":"));
			String id_param = user_dev_id.substring(user_dev_id.indexOf(":")+1);
			String newParam = user_param+id_param;

			for (int i = 0; i < domainsToSend.size(); i++) {
				String domainToGetKey = (String)inStream.readObject();//dominio
				byte[] imagemCifrada = (byte[]) inStream.readObject();//imagem cifradas
				File f = new File("Server/files/"+domainToGetKey+"/"+newParam);
				f.mkdirs();

				File ff = new File("Server/files/"+domainToGetKey+"/"+newParam+"/"+parametro);
				FileOutputStream fos = new FileOutputStream(ff);
				fos.write(imagemCifrada);
				fos.close();
				System.err.print(inStream.readObject()); //força a leitura da imagem a terminar
			}
			outStream.writeObject("OK");
		}

		private void rt (String user, String parametro, ObjectOutputStream outStream, ObjectInputStream inStream) throws IOException, UnrecoverableKeyException, KeyStoreException, NoSuchAlgorithmException, ClassNotFoundException {
			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String dUsers = null;
			//String devices = null;

			Boolean domainFounded = false;
			Boolean userFounded = false;
			
			if (!dFile.hasNextLine()) {
				outStream.writeObject(false); //validate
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
					//dFile = new Scanner(domains);
				//
					//StringBuffer s = new StringBuffer();
				//
					//while (dFile.hasNextLine()) {
					//	domain = dFile.nextLine();
					//	devices = domain.substring(domain.lastIndexOf('-')+1);
					//	domain = domain.substring(0, domain.indexOf(":"));
					//
					//	String[] devs = devices.split(" ");
					//	StringBuilder sb = new StringBuilder();
					//	if (domain.equals(parametro)) {
					//		for (String dev : devs) {
					//			if (dev.length() != dev.indexOf(",")+1) {
					//				sb.append(dev + " ");
					//			}
					//		}
					//		s.append(domain + ": " + sb.toString() + "\n");
//
					//	}
					//}
					//dFile.close();
					//String temperaturas = "Server/files/temps.txt";
					//File temps = new File(temperaturas);
					//FileWriter t = new FileWriter(temperaturas);
					//if (s.toString().substring(s.toString().indexOf(":")).length() == 3) {
					//	t.write("");
					//}
					//else {
					//	t.write(s.toString());
					//}
					//t.close();
					
					List<File> tempFiles = new ArrayList<>();
					File dir = new File("Server/files");
					String[] flist = dir.list();
					if (flist == null) { 
						System.out.println("Empty files directory.");
					}
					else {
						for (int i = 0; i < flist.length; i++) { 
							String filename = "Server/files/"+flist[i];
							if (filename.equals("Server/files/"+domain)) { //Verifica se a pasta do dominio extiste
								System.out.println(filename + " found");
								File domainDir = new File(filename);
								String[] fflist = domainDir.list();
								if (fflist == null) {
									System.out.println("Empty domain directory.");
									break;
								}
								else {
									for (int j = 0; j < fflist.length; j++) {
										String userFile = "Server/files/"+flist[i]+"/"+fflist[j];
										File temps = new File(userFile + "/temps.txt");
										if (temps.exists()) {
											tempFiles.add(temps);
										}
									}
								}
							} 
						}
					}
					if (tempFiles.size() == 0) {
						outStream.writeObject(false); //validate
						outStream.writeObject("NODATA # não existem dispositivos com temperaturas neste dominio");
					}
					else {
						outStream.writeObject(true); //validate
						boolean exist = (boolean)inStream.readObject();
						if (exist) {
							
							String domainReceived = (String)inStream.readObject();//dominio que ainda nao possui a chave
							//if (keyStore.containsAlias(domainReceived+user)) {
								String domrec = "Server/stores/dom_"+domainReceived+user+"_Key.txt";
								File f = new File(domrec);
								if (f.exists()) {
									FileInputStream fis = new FileInputStream("Server/stores/dom_"+domainReceived+user+"_Key.txt");
									byte[] encyptedKey = fis.readAllBytes();
									fis.read(encyptedKey);
									fis.close();
									//SecretKey encyptedKey = (SecretKey) keyStore.getKey(domainReceived+user, user.toCharArray());
									outStream.writeObject(encyptedKey);//chave cifrada
									//}
								}
						}

						outStream.writeObject(tempFiles.size());//numero de ficheiros de temperaturas

						for (File tempFile : tempFiles) {
							outStream.writeInt((int)tempFile.length());//tamanho do ficheiro temp
	
							FileInputStream fileInputStream = new FileInputStream(tempFile);
	
							byte[] buffer = new byte[4*1024];
							int bytesRead;
	
							while ((bytesRead = fileInputStream.read(buffer)) != -1) {
								outStream.write(buffer, 0, bytesRead);//ficheiro temp
							}
							fileInputStream.close();

							outStream.writeObject("");//Forçar leitura de bytes a acabar
						}
						//outStream.writeObject((SecretKey)keyStore.getKey(domain+user, user.toCharArray()));
						outStream.writeObject("OK");
					}
				}
			}
		}

		private void ri (String user, String parametro, ObjectOutputStream outStream, ObjectInputStream inStream) throws IOException, UnrecoverableKeyException, KeyStoreException, NoSuchAlgorithmException, ClassNotFoundException {
			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String domain = null;
			String ownerDomain = null;
			String devices = null;
			String dUsers = null;
			//String user_param = null;
			//String id_param = null;
			//String newParam = null;
			String domainOfUserId = null;

			Boolean userFounded = false;
			Boolean deviceFounded = false;
			//Boolean dataFounded = false;
			
			while (dFile.hasNextLine()) {
				domain = dFile.nextLine();
				ownerDomain = domain.substring(domain.indexOf(":")+1, domain.indexOf("-"));
				dUsers = domain.substring(domain.indexOf("-")+1, domain.lastIndexOf('-'));
				devices = domain.substring(domain.lastIndexOf('-')+1);
				domain = domain.substring(0, domain.indexOf(":"));
			

				if (user.equals(ownerDomain) | dUsers.contains(user + " ")){
					userFounded = true;
					if (devices.contains(parametro)) {
						domainOfUserId = domain;
						deviceFounded = true;
						//user_param = parametro.substring(0, parametro.indexOf(":"));
						//id_param = parametro.substring(parametro.indexOf(":")+1);
						//newParam = user_param+id_param;

						//File imageDir = new File("Server/files");
						//String[] flist = imageDir.list();
						//if (flist == null) { 
						//	System.out.println("Empty directory."); 
						//	break;
						//}
						//else {
						//	for (int i = 0; i < flist.length; i++) { 
						//		String filename = flist[i]; 
						//		if (filename.equals(newParam)) { 
						//			System.out.println(filename + " found"); 
						//			dataFounded = true;
						//			break;
						//		} 
						//	}
						//	break;
						//}
					}
				}
				else {
					break;
				}
			}
			dFile.close();

			if (!userFounded) {
				outStream.writeObject(false);
				outStream.writeObject("NOPERM # sem permissões");
				return;
			}
			else if (!deviceFounded) {
				outStream.writeObject(false);
				outStream.writeObject("NOID # esse device id não existe");
				return;
			}
			//else if (!dataFounded) {
			//	outStream.writeObject(false);
			//	outStream.writeObject(" NODATA # esse device id não publicou dados");
			//}
			else if (userFounded && deviceFounded/* && dataFounded*/) {

				File imageFile = null;
				String imageName = null;
				File dir = new File("Server/files");
				String[] flist = dir.list();
				if (flist == null) { 
					System.out.println("Empty directory.");
				}
				else {
					for (int i = 0; i < flist.length; i++) { 
						String filename = "Server/files/"+flist[i];
						if (filename.equals("Server/files/"+domainOfUserId)) { //Verifica se a pasta do dominio extiste
							System.out.println(filename + " found");
							File domainDir = new File(filename);
							String[] fflist = domainDir.list();
							if (fflist == null) {
								System.out.println("Empty directory.");
								break;
							}
							else {
								for (int j = 0; j < fflist.length; j++) {
									String userFile = "Server/files/"+flist[i]+"/"+fflist[j];
									File userDir = new File(userFile);
									String[] ffflist = userDir.list();
									if (ffflist == null) {
										System.out.println("Empty directory.");
										break;
									}
									else {
										for (int k = 0; k < ffflist.length; k++) {
											String imageF = "Server/files/"+flist[i]+"/"+fflist[j]+"/"+ffflist[k];
											File image = new File(imageF);
											if (image.exists() && !imageF.equals(userFile + "/temps.txt")) {
												imageFile = image;
												imageName = imageF.substring(imageF.lastIndexOf("/")+1);
											}
										}
									}
								}
							}
						} 
					}
				}
				if (imageFile == null) {
					outStream.writeObject(false);//validate
					outStream.writeObject(" NODATA # esse device id não publicou dados");
				}
				else {
				outStream.writeObject(true);//validate
				outStream.writeObject(domainOfUserId);//Dominio do user_dev_id
				boolean hasKey = (boolean)inStream.readObject();//tem ou nao tem chave
				if (!hasKey) {
					//if (keyStore.containsAlias(domainOfUserId+user)) {
					String domrec = "Server/stores/dom_"+domainOfUserId+user+"_Key.txt";
					File f = new File(domrec);
					if (!f.exists()) {
						FileInputStream fis = new FileInputStream("Server/stores/dom_"+domainOfUserId+user+"_Key.txt");
						byte[] encyptedKey = fis.readAllBytes();
						fis.read(encyptedKey);
						fis.close();
						//SecretKey encyptedKey = (SecretKey) keyStore.getKey(domainOfUserId+user, user.toCharArray());
						outStream.writeObject(encyptedKey);//chave cifrada
					}
					//}
				}

				FileInputStream fis = new FileInputStream(imageFile);
        		byte[] bytes = new byte[(int) imageFile.length()];
        		fis.read(bytes);
        		fis.close();

				outStream.writeObject(bytes);//imagem cifrada

				//outStream.writeInt((int)imageFile.length());//tamanho do ficheiro temp
			//
				//FileInputStream fileInputStream = new FileInputStream(imageFile);
			//
				//byte[] buffer = new byte[4*1024];
				//int bytesRead;
			//
				//while ((bytesRead = fileInputStream.read(buffer)) != -1) {
				//	outStream.write(buffer, 0, bytesRead);//ficheiro temp
				//}
				//fileInputStream.close();
			//
				//outStream.writeObject("");//Forçar leitura de bytes a acabar


				
				//File imageFile = new File("Server/files/"+ domain + newParam);
				//String[] list = imageFile.list();
				//File image = new File("Server/files/" + newParam + "/" + list[0]);
				
				//outStream.writeLong(imageFile.length());
				outStream.writeObject(imageName);//nome do ficheiro
				outStream.writeObject("OK");

				//BufferedImage imagem = ImageIO.read(image);
				//ImageIO.write(imagem, "jpg", outStream);
				//outStream.writeObject("");
				}
			}
		}

		public static void myDomains(String user_dev_id, ObjectOutputStream outStream) throws IOException {

			String dom = "Server/domains.txt";
			File domains = new File(dom);
			Scanner dFile = new Scanner(domains);

			String line = null;
			String domain = null;
			List<String> domainsToSend = new ArrayList<>();

			while (dFile.hasNextLine()) {
				line = dFile.nextLine();
				domain = line.substring(0, line.indexOf(':'));
				if (line.contains(user_dev_id)) {
					domainsToSend.add(domain);
				}
			}
			dFile.close();

			outStream.writeObject(domainsToSend.size());//numero de dominios
			for (String domainToSend : domainsToSend) {
				outStream.writeObject(domainToSend);//dominio
			}
			outStream.writeObject("OK");
		}
		
	}

//-----------------------------------------------------------------------//
	/**
	 * Cria um nonce aleatorio de 8 bytes
	 * @return
	 */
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

	/**
	 * Método para converter bytes para um long
	 * @param bytes
	 * @return
	 */
    private static long bytesToLong(byte[] bytes) {
        long result = 0;
        for (int i = 0; i < bytes.length; i++) {
            result <<= 8;
            result |= (bytes[i] & 0xFF);
        }
        return result;
    }

	public static void isNotRegistered (String user, long nonceSended, ObjectInputStream inStream, ObjectOutputStream outStream, FileWriter fWriter) throws Exception {
		long nonceReceived = (long) inStream.readObject();
		if (nonceReceived != nonceSended) { 
			outStream.writeObject("O registo e a autenticação não foram bem-sucedidos.");
			return;
		}
		byte[] signature = (byte[]) inStream.readObject();
		byte [] n = longToBytes(nonceReceived);
		//Certificate cert = (Certificate) inStream.readObject();
		//PublicKey pk = cert.getPublicKey();

		long fileSize = (long) inStream.readObject();
		byte[] streamImagem = inStream.readNBytes((int)fileSize*4);
		String certName = "Server/stores/" + user + ".cer";
		File file = new File(certName);
		OutputStream os = new FileOutputStream(file);
		os.write(streamImagem);
		os.close();
		System.out.println((String) inStream.readObject());


		Certificate cert = loadCertificate(file);
		PublicKey pk = cert.getPublicKey();
		
		Signature s = Signature.getInstance("MD5withRSA");
		s.initVerify(pk);
		s.update(n);
		if (s.verify(signature)) {
			outStream.writeObject(true);
			fWriter.write(user + ":" + certName + "\n");
			fWriter.close();
		}
		else {
			outStream.writeObject(false);;
		}
	}

	public static boolean isRegistered (long nonce, ObjectInputStream inStream, ObjectOutputStream outStream, PublicKey pk) throws ClassNotFoundException, IOException, NoSuchAlgorithmException, InvalidKeyException, SignatureException {
		byte[] signature = (byte[])inStream.readObject();
		byte [] n = longToBytes(nonce);
		Signature s = Signature.getInstance("MD5withRSA");
		s.initVerify(pk);
		s.update(n);
		if (s.verify(signature)) {
			outStream.writeObject(true);
			return true;
		}
		else {
			outStream.writeObject(false);
			return false;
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
		int c2FA = sr.nextInt(100000);
		String email = (String)inStream.readObject();//email
		URL url = new URL("https://lmpinto.eu.pythonanywhere.com/2FA?e=" + email + "&c=" + c2FA + "&a=" + twoFA_APIKey);
		HttpURLConnection con = (HttpURLConnection) url.openConnection();
		con.setRequestMethod("GET");
		int responseCode = con.getResponseCode();
 		System.out.println("Response Code: " + responseCode);
		con.disconnect();

		int c2FAReceived = (int) inStream.readObject();//codigo
		if (c2FA == c2FAReceived) {
			outStream.writeObject(true);
		}
		else {
			outStream.writeObject(false);
		}

	}

	private void encriptUserFile(SecretKey key, String fileName, String passCypher, byte[] iv, byte[]salt, int iterations) throws NoSuchAlgorithmException, InvalidKeySpecException, NoSuchPaddingException, InvalidKeyException, IOException, IllegalBlockSizeException, BadPaddingException, InvalidAlgorithmParameterException {
		// Initialize Cipher with the SecretKey
        Cipher c = Cipher.getInstance("PBEWithHmacSHA256AndAES_128");
        //byte[] salt = { (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		//byte[] iv = { (byte) 0xd3, (byte) 0x45, (byte) 0xb7, (byte) 0x37, (byte) 0x78, (byte) 0x8a, (byte) 0xcd, (byte) 0x2e, (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		PBEParameterSpec paramSpec = new PBEParameterSpec(salt, iterations, new IvParameterSpec(iv));
		c.init(Cipher.ENCRYPT_MODE, key, paramSpec);

		// Read the contents of the file and encrypt them
        FileInputStream fis = new FileInputStream(fileName);
        byte[] input = fis.readAllBytes();
		fis.read(input);
        fis.close();
        byte[] encryptedData = c.doFinal(input);

		// Write the encrypted data back to the file
        FileOutputStream fos = new FileOutputStream(fileName);
        fos.write(encryptedData);
        fos.close();
	}

	public static void decryptUserFile(SecretKey key, String fileName, String password, byte[] iv, byte[]salt, int iterations) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, IOException, IllegalBlockSizeException, BadPaddingException, InvalidAlgorithmParameterException {
        // Initialize Cipher with the SecretKey
        Cipher cipher = Cipher.getInstance("PBEWithHmacSHA256AndAES_128");
		//byte[] salt = { (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		//byte[] iv = { (byte) 0xd3, (byte) 0x45, (byte) 0xb7, (byte) 0x37, (byte) 0x78, (byte) 0x8a, (byte) 0xcd, (byte) 0x2e, (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		PBEParameterSpec paramSpec = new PBEParameterSpec(salt, iterations, new IvParameterSpec(iv));
        cipher.init(Cipher.DECRYPT_MODE, key, paramSpec);

        // Read the encrypted contents of the file and decrypt them
        FileInputStream fis = new FileInputStream(fileName);
        byte[] input = fis.readAllBytes();
        fis.read(input);
        fis.close();
        byte[] decryptedData = cipher.doFinal(input);

        // Write the decrypted data back to the file
        FileOutputStream fos = new FileOutputStream(fileName);
        fos.write(decryptedData);
        fos.close();
		System.out.println("Decifrou");
    }

	public static boolean verifyUser(String user, SecretKey key, String fileName, String password, byte[] iv, byte[]salt, int iterations) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException, IOException, InvalidAlgorithmParameterException{
		boolean result = false;
		decryptUserFile(key, "Server/users.txt", passCypher, iv, salt, iterations);
		File users = new File(fileName);
		Scanner sFile = new Scanner(users);
		if(!sFile.hasNextLine()) {
			sFile.close();
			return result;
		}
		else {
			while(sFile.hasNextLine()) {
				String user_pass_file = sFile.nextLine();
				int index = user_pass_file.indexOf(":");
				String user_file = user_pass_file.substring(0, index);
				
				if (user.equals(user_file)) {
					result = true;
					break;
				}
			}
		}
		sFile.close();
		return result;
	}

	public static Certificate loadCertificate(File filePath) throws CertificateException, IOException{
        // Carregar o arquivo de certificado
        FileInputStream inputStream = new FileInputStream(filePath);
        
        // Criar um CertificateFactory para certificados X.509
        CertificateFactory certificateFactory = CertificateFactory.getInstance("X.509");
        
        // Gerar o certificado a partir do InputStream
        Certificate certificate = certificateFactory.generateCertificate(inputStream);
        
        // Fechar o fluxo de entrada
        inputStream.close();
        
        return certificate;
    }

	public static void atestar(long nonce, ObjectInputStream inputStream, byte[] calculatedHashClient, ObjectOutputStream outputStream) throws IOException, NoSuchAlgorithmException {
		byte[] nonceBytes = longToBytes(nonce);
        File exe = new File("Server/client_copy/IoTDevice.class");
		FileInputStream in = new FileInputStream(exe);
		byte[] exeBytes = in.readAllBytes();
		in.close();
        //byte[] exeBytes = Files.readAllBytes(exe.toPath());

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(nonceBytes);
        output.write(exeBytes);
        byte[] concatenatedBytes = output.toByteArray();
        output.close();

        byte[] calculatedHashServer = calculateHash(concatenatedBytes);
		outputStream.writeObject(MessageDigest.isEqual(calculatedHashClient, calculatedHashServer));
	}

	public static byte[] calculateHash(byte[] concatenatedBytes) throws NoSuchAlgorithmException, IOException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashBytes = digest.digest(concatenatedBytes);
        //FileInputStream fis = new FileInputStream(file);
        //byte[] buffer = new byte[8192];
        //int read;
        //while ((read = fis.read(buffer)) != -1) {
        //    digest.update(buffer, 0, read);
        //}
        //fis.close();
        return hashBytes;
    }

	private static void writeSaltAndIterationsToFile(byte[] salt, int iterations, byte[] iv) {
        try {
            // Abre um FileWriter para escrever no arquivo
            //FileWriter writer = new FileWriter("Server/stores/usersKeySaltIte.txt");
			FileOutputStream writerS = new FileOutputStream("Server/stores/salt.txt");
			FileWriter writerI = new FileWriter("Server/stores/ite.txt");
			FileOutputStream writerIv = new FileOutputStream("Server/stores/iv.txt");

            // Escreve o salt e as iterações no arquivo
            writerS.write(salt);
			System.out.println(iterations +"ssssssssssssssssssssssss");
            writerI.write(iterations +"\n");
			writerIv.write(iv);
 
            // Fecha o FileWriter
            writerS.close();
			writerI.close();
			writerIv.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static List<Object> readSaltAndIterationsFromFile() {
        String[] saltAndIte = new String[3];
		List<Object> a = new ArrayList<>();
        try {

            // Abre um FileReader para ler o arquivo
            FileReader reader = new FileReader("Server/stores/ite.txt");
            BufferedReader bufferedReaderIte = new BufferedReader(reader);
			FileInputStream bufferedReaderS = new FileInputStream("Server/stores/salt.txt");
			FileInputStream bufferedReaderIv = new FileInputStream("Server/stores/iv.txt");

            // Lê o salt e as iterações do arquivo
            a.add(bufferedReaderS.readAllBytes());
            a.add(bufferedReaderIte.readLine());
			a.add(bufferedReaderIv.readAllBytes());

            // Extrai o salt e as iterações dos strings lidos
            //String[] saltParts = saltLine.split(": ");
            //saltAndIte[0] = saltParts[1];

            //String[] iterationsParts = iterationsLine.split(": ");
            //saltAndIte[1] = iterationsParts[1];

			//String [] ivParts = ivLine.split(": ");
			//saltAndIte[2] = ivParts[1];

            // Fecha o FileReader
            reader.close();
			bufferedReaderIv.close();
			bufferedReaderS.close();
			bufferedReaderIte.close();

        } catch (IOException e) {
            e.printStackTrace();
        }

        return a;
    }

}