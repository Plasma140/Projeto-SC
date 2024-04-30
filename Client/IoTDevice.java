package Client;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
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
import java.net.Socket;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.SignatureException;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.spec.InvalidKeySpecException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Scanner;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;
import javax.net.SocketFactory;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

public class IoTDevice {

    private static String keyStoreName;
    private static String truststoreName;
    private static String passDomainKey;
    private static FileInputStream kfile;
    private static byte[] salt;
    
    public static void main(String[] args) throws InvalidKeySpecException {  

        System.err.println("Entrou");

        String serverAddress = args[0];
        String ip = serverAddress.split(":")[0];
        int port = Integer.parseInt(serverAddress.split(":")[1]);
        truststoreName = args[1];
        keyStoreName = args[2];
        String keyStorePassword = args[3];
        String dev_id = args[4];
        String user_id = args[5];

        IoTDevice myClient2 = new IoTDevice();

        SSLSocket cSoc;
        //String user = null;
        //String pass = null;

        try {
            // Configura o keystore para o cliente //
            String keyStorePath = "Client/stores/"+ user_id + "/" + keyStoreName;
            //File keyStoreFile = new File(keyStorePath);
            KeyStore keyStore = KeyStore.getInstance("JCEKS");
            kfile = new FileInputStream(keyStorePath);
            keyStore.load(kfile, null);

            System.setProperty("javax.net.ssl.keyStoreType", "JCEKS");
            System.setProperty("javax.net.ssl.keyStore", keyStorePath);
            System.setProperty("javax.net.ssl.keyStorePassword", keyStorePassword);
            
            // Configura o gerenciador de chaves para o SSLContext //
            //KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            //keyManagerFactory.init(keyStore, keyStorePassword.toCharArray());
            
            // Configura o truststore para o cliente //
            String trustStorePath = "Client/stores/"+ user_id + "/" + truststoreName;
            //File truthStorFile = new File(trustStorePath);
            KeyStore trustStore = KeyStore.getInstance("JCEKS");
            FileInputStream tFile = new FileInputStream(trustStorePath);
            trustStore.load(tFile, null);

            System.setProperty("javax.net.ssl.trustStoreType", "JCEKS");
            System.setProperty("javax.net.ssl.trustStore", trustStorePath);
            System.setProperty("javax.net.ssl.trustStorePassword", keyStorePassword);
            
            // Configura o gerenciador de trust para o SSLContext //
            //TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            //trustManagerFactory.init(trustStore);
            
            // Configura o contexto SSL //
            //SSLContext sslContext = SSLContext.getInstance("TLS");
            //sslContext.init(keyManagerFactory.getKeyManagers(), trustManagerFactory.getTrustManagers(), null);
            
            // Cria o socket SSL //
            SocketFactory socketFactory = SSLSocketFactory.getDefault();
            cSoc = (SSLSocket) socketFactory.createSocket(ip, port);
            
            ObjectInputStream in = new ObjectInputStream(cSoc.getInputStream());
            ObjectOutputStream out = new ObjectOutputStream(cSoc.getOutputStream());
            
            //System.err.println("Introduzir Username");
            //user = sc.nextLine();
            //System.err.println("Introduzir Password");
            //pass = sc.nextLine();

            File cerFile = new File("Client/stores/"+ user_id + "/" + user_id + "Cer.cer");
            Certificate cert = loadCertificate(cerFile);

            out.writeObject(user_id);// Escreve user
            //out.writeObject(cert);// Escreve pass
            //String fromServer = (String) in.readObject();//Lê se o user foi encontrado
            boolean userExist = (boolean) in.readObject();//Lê se o user está registado
            long nonce = (long) in.readObject();
            //Boolean correctPass = (Boolean) in.readObject();//Lê se a pass está certa
            if (!userExist) {
                isNotRegistered(user_id, nonce, (PrivateKey) keyStore.getKey(user_id, keyStorePassword.toCharArray()), cert, out);
                System.out.println("nonce");
                boolean registed = (boolean) in.readObject();
                if (registed) {
                    System.out.println("Codigo de autenticacao enviado para o seu mail");
                }
                else {
                    System.out.println("A autenticado nao foi bem sucedida");
                    return;
                }
            }
            else {
                isRegistered(nonce, (PrivateKey) keyStore.getKey(user_id, keyStorePassword.toCharArray()), out);
                boolean registed = (boolean) in.readObject();
                if (registed) {
                    System.out.println("Codigo de autenticacao enviado para o seu mail");
                }
                else {
                    System.out.println("A autenticado nao foi bem sucedida");
                }

            }
            //while (!correctPass) {
            //    System.err.println(autentication);
            //    System.err.println("Introduzir Password");
            //    pass = sc.nextLine();
            //    out.writeObject(pass);// Escreve pass caso esteja errada
            //    autentication = (String) in.readObject();//Lê se a pass está errada | novo user
            //    correctPass = (Boolean) in.readObject();//Lê se a pass está certa
            //    if (correctPass) {
            //        System.err.println(fromServer + autentication);
            //    }
            //}

            c2fa(user_id,out, in);

/*************************************************************************************************************************************/
            Boolean correctDev_id = false;
            //System.err.println("Por favor introduza um numero inteiro para identificar o seu dispositivo");
            //dev_id = sc.nextLine();
            out.writeObject(dev_id);//Envia dev_id
            //if (dev_id.equals("")) {
            //    while (!existId) {
            //        System.err.println("Por favor introduza um numero inteiro para identificar o seu dispositivo");
            //        dev_id = sc.nextLine();
            //        if (!dev_id.equals("")) {
            //            existId = true;
            //        }
            //    }
            //}

            //out.writeObject(dev_id);// Escreve dev_id
            
            correctDev_id = (Boolean) in.readObject();// Lê se a dev_id já existe ou não
            if (!correctDev_id) {
                System.err.println("NOK-DEVID # Identificador já em uso\n");
                System.exit(-1);
            }
            else {
                System.err.println("OK-DEVID # Identificador aceite\n");
                long nonce2 = (long)in.readObject();
                atestar(nonce2, out);
            }

            boolean validHash = (boolean) in.readObject();

            if (!validHash) {
                System.out.println("NOK-TESTED\n");
                System.exit(-1);
            }
            System.out.println("OK-TESTED\n");

/*************************************************************************************************************************************/

            Scanner sc = new Scanner(System.in);
            String comando_completo = null;
            while (true) {
                System.out.println("Comandos disponiveis");
                System.out.println("- CREATE <dm> # Criar dominio - utilizador e Owner");
                System.out.println("- ADD <user1> <dm> <password-dominio> # Adicionar utilizador <user1> ao domínio <dm>");
                System.out.println("- RD <dm> # Registar o Dispositivo atual no domínio <dm>");
                System.out.println("- ET <float> # Enviar valor <float> de Temperatura para o servidor.");
                System.out.println("- EI <filename.jpg> # Enviar Imagem <filename.jpg> para o servidor.");
                System.out.println("- RT <dm> # Receber as ultimas medicoes de Temperatura de cada dispositivo do domínio <dm>, desde que o utilizador tenha permissoes.");
                System.out.println("- RI <user-id>:<dev_id> # Receber o ficheiro Imagem do dispositivo <user-id>:<dev_id> do servidor, desde que o utilizador tenha permissoes.");
                System.out.println("- MYDOMAINS # Imprime a lista de dominios aos quais o dispositivo pertence");

                comando_completo = sc.nextLine();
                if (comando_completo.toLowerCase().equals("mydomains")) {
                    out.writeObject(comando_completo);//Escreve o comando
                    out.writeObject(user_id);//Escreve os parametros
                    int numOfDomains = (int) in.readObject();//numero de dominios
                    for (int i = 0; i < numOfDomains; i++) {
                        System.out.println(in.readObject());//dominio
                    }
                    System.out.println(in.readObject());//OK e NOK
                }
                else {
                    String comando = comando_completo.substring(0, comando_completo.indexOf(" ")).toLowerCase();
                    String parametros = comando_completo.substring(comando_completo.indexOf(" ") + 1,
                            comando_completo.length());
                    String userToAdd = null;
                    if (comando.equals("add")) {
                        passDomainKey = parametros.substring(parametros.lastIndexOf(" ") + 1);
                        userToAdd = parametros.substring(0, parametros.indexOf("@"));

                        out.writeObject(comando);// Escreve o comando
                        out.writeObject(parametros);// Escreve os parametros

                        File saltIte = new File("Client/stores/" + user_id + "/saltIte" + user_id + ".txt");
                        Scanner scs = new Scanner(saltIte);
                        int iterations = 500;
                        byte[] salt = new byte[8];
                        if (!scs.hasNextLine()) {
                            SecureRandom rand = new SecureRandom();
                            rand.nextBytes(salt);
                            iterations = rand.nextInt(500, 1000);
                            writeSaltAndIterationsToFile(salt, iterations, user_id);
                        } else {
                            List<Object> a = readSaltAndIterationsFromFile(user_id);
                            // salt = satlAndIte[0].getBytes();
                            //iterations = Integer.parseInt(satlAndIte[1]);
                            int y = 0;
					        for (Object obj : a) {
					        	System.out.println(obj.getClass());
					        	if (obj instanceof byte[] && y== 0) {
					        		salt = (byte[]) obj;
					        		y++;
					        	}
					        	else if (y==1){
					        		iterations = Integer.parseInt(obj.toString());
					        	}
					        }
                        }

                        boolean validate = (boolean) in.readObject();// validate
                        if (validate) {
                            String domain = (String) in.readObject();
                            // byte[] salt = { (byte) 0xbc, (byte) 0x4d, (byte) 0x2a, (byte) 0x8c, (byte)
                            // 0xf4, (byte) 0x90, (byte) 0xa3, (byte) 0xda };
                            // Generate a SecretKey based on the password
                            // String s = "Client/stores/"+ user_id + "/"+"DomainKey"+user_id+".txt";
                            String s = "Client/stores/" + user_id + "/" + domain + "_Key.txt";
                            File file = new File(s);
                            SecretKey domainKey = null;
                            if (!file.exists()) {
                                PBEKeySpec keySpec = new PBEKeySpec(passDomainKey.toCharArray(), salt, iterations, 128); // pass,
                                                                                                                         // salt,
                                                                                                                         // iterations
                                SecretKeyFactory kf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                                SecretKey tmp = kf.generateSecret(keySpec);
                                domainKey = new SecretKeySpec(tmp.getEncoded(), "AES");
                                // keyStore.setKeyEntry("DomainKey", key, passDomainKey.toCharArray(), null);
                                // FileOutputStream fos = new FileOutputStream(keyStorePath);
                                // keyStore.store(fos, keyStorePassword.toCharArray());
                                // fos.close();
                                FileOutputStream fos = new FileOutputStream(file);
                                fos.write(tmp.getEncoded());
                                fos.close();
                                System.out.println("Chave Secreta de Dominio Criada");
                            } else {
                                //FileReader reader = new FileReader(file);
                                //BufferedReader bufferedReader = new BufferedReader(reader);
                                FileInputStream bufferedReader = new FileInputStream(file);
                                domainKey = new SecretKeySpec(bufferedReader.readAllBytes(), "AES");
                                //reader.close();
                                bufferedReader.close();
                            }

                            // PublicKey publicKey = (PublicKey)in.readObject();//Recebe chave publica
                            System.out.println(userToAdd);
                            PublicKey publicKey = trustStore.getCertificate(userToAdd).getPublicKey();
                            byte[] cypherDomKey = addUserDomainKey((SecretKey) domainKey, publicKey);
                            SecretKey se = new SecretKeySpec(cypherDomKey, "AES");
                            out.writeObject(cypherDomKey);// Envia chave de dominio cifrada
                        }
                        System.err.println(in.readObject());// Lê os OK's e o NOK's
                    } else if (comando.equals("et")) {
                        try {
                            @SuppressWarnings("unused")
                            Float parametro = Float.parseFloat(parametros);
                            out.writeObject(comando);// Escreve o comando
                            out.writeObject(parametros);// Escreve os parametros
                            parametros = parametros + "\n";
                            boolean validate = (boolean) in.readObject(); // validate
                            if (validate) {

                                List<String> domains = new ArrayList<>();
                                int numOfDomains = (int) in.readObject();// numero de dominios a que pertence
                                for (int i = 0; i < numOfDomains; i++) {
                                    String domain = (String) in.readObject();// dominios a que pertence
                                    domains.add(domain);
                                }

                                int domainWithoutKey = 0;
                                List<String> domainsWithoutKey = new ArrayList<>();
                                for (String domain : domains) { // Buscar dominios que ainda nao possui a chave
                                    String domrec = "Client/stores/" + user_id + "/" + domain + "_Key.txt";
                                    File f = new File(domrec);
                                    if (!f.exists()) {
                                        // if (!keyStore.containsAlias(domain)) {
                                        domainsWithoutKey.add(domain);
                                        domainWithoutKey++;
                                    }
                                }

                                out.writeObject(domainWithoutKey);// numero de dominios a que pertence mas nao tem a
                                                                  // chave
                                System.out.println("numero de dominios a que pertence mas nao tem a chave");
                                for (String domain : domainsWithoutKey) { // Buscar dominios que ainda nao possui a
                                                                          // chave
                                    String domrec = "Client/stores/" + user_id + "/" + domain + "_Key.txt";
                                    File f = new File(domrec);
                                    if (!f.exists()) {
                                        // if (!keyStore.containsAlias(domain)) {
                                        out.writeObject(domain);// dominio que ainda nao possui a chave
                                        byte[] cypherKey = (byte[]) in.readObject();
                                        SecretKey secretKey = new SecretKeySpec(cypherKey, "AES");// chave cifrada
                                        userToAdd = user_id.substring(0, user_id.indexOf("@"));
                                        byte[] domainKey = decifrarDomainKey(secretKey,(PrivateKey) keyStore.getKey(user_id, userToAdd.toCharArray()));
                                        // SecretKey dKey = new SecretKeySpec(domainKey, "AES");
                                        // keyStore.setKeyEntry(domain, dKey, domain.toCharArray(), null);
                                        // FileOutputStream fos = new FileOutputStream(keyStorePath);
                                        // keyStore.store(fos, keyStorePassword.toCharArray());
                                        FileOutputStream fos = new FileOutputStream(f);
                                        fos.write(domainKey);
                                        fos.close();

                                    }
                                }

                                for (String domain : domains) { // Enviar temperaturas cifradas
                                    System.out.println("Enviar temperaturas cifradas");
                                    //FileReader reader = new FileReader("Client/stores/" + user_id + "/" + domain + "_Key.txt");
                                    //BufferedReader bufferedReader = new BufferedReader(reader);
                                    FileInputStream bufferedReader = new FileInputStream("Client/stores/" + user_id + "/" + domain + "_Key.txt");
                                    byte[] k = bufferedReader.readAllBytes();
                                    //reader.close();
                                    bufferedReader.close();
                                    SecretKey dKey = new SecretKeySpec(k, "AES");
                                    byte[] tempsCifradas = cifrarDados(dKey, parametros.getBytes());
                                    out.writeObject(domain);// dominio
                                    out.writeObject(tempsCifradas);// temperaturas cifradas
                                }

                            }
                            System.err.println(in.readObject());// Lê os OK's e o NOK's

                        } catch (NumberFormatException e) {
                            System.err.println("NOK");
                        }
                    } else if (comando.equals("rt")) {

                        out.writeObject(comando);// Escreve o comando
                        out.writeObject(parametros);// Escreve os parametros

                        Boolean validate = (Boolean) in.readObject();
                        if (validate) {
                            String domrec = "Client/stores/" + user_id + "/" + parametros + "_Key.txt";
                            System.out.println(domrec);
                            File f = new File(domrec);
                            out.writeObject(!f.exists());/////
                            if (!f.exists()) {
                                // if (!keyStore.containsAlias(parametros)) {
                                out.writeObject(parametros);// dominio que ainda nao possui a chave
                                byte[] cypherKey = (byte[]) in.readObject();
                                SecretKey encDomainKey = new SecretKeySpec(cypherKey, "AES");// chave cifrada
                                userToAdd = user_id.substring(0, user_id.indexOf("@"));
                                byte[] domainKey = decifrarDomainKey(encDomainKey, (PrivateKey) keyStore.getKey(user_id, userToAdd.toCharArray()));
                                // SecretKey dKey = new SecretKeySpec(domainKey, "AES");
                                // keyStore.setKeyEntry(parametros, (SecretKey) dKey, parametros.toCharArray(),
                                // null);
                                // FileOutputStream fos = new FileOutputStream(keyStorePath);
                                // keyStore.store(fos, keyStorePassword.toCharArray());
                                FileOutputStream fos = new FileOutputStream(f);
                                fos.write(domainKey);
                                fos.close();
                            }
                            System.out.println("antes");
                            int numOfTempsFiles = (int) in.readObject();// numero de ficheiros de temperaturas
                            System.out.println("depois");
                            List<byte[]> tempsFiles = new ArrayList<>();
                            for (int i = 0; i < numOfTempsFiles; i++) {
                                //FileReader reader = new FileReader("Client/stores/" + user_id + "/" + parametros + "_Key.txt");
                                //BufferedReader bufferedReader = new BufferedReader(reader);
                                FileInputStream bufferedReader = new FileInputStream("Client/stores/" + user_id + "/" + parametros + "_Key.txt");
                                byte[] k = bufferedReader.readAllBytes();
                                //reader.close();
                                bufferedReader.close();

                                SecretKey dKey = new SecretKeySpec(k, "AES");
                                int tempSize = in.readInt();// tamanho do ficheiro temp
                                byte[] b = in.readNBytes(tempSize * 4);// ficheiro temp
                                System.err.println(in.readObject());// Forçar leitura de bytes a acabar
                                tempsFiles.add(decifrarDados(dKey, b));
                            }

                            File temps = new File("Client/stores/" + user_id + "/temps.txt");
                            if (temps.exists()) {
                                temps.delete();
                            }
                            for (byte[] tempFile : tempsFiles) {
                                OutputStream os = new FileOutputStream(temps, true);
                                os.write(tempFile);
                                os.close();
                            }
                            System.err.println((String) in.readObject() + "," + temps.length() + " (long), seguido de "
                                    + temps.length() + " bytes de dados");// Lê os OK's e o NOK's
                        } else {
                            System.err.println((String) in.readObject());// Lê os OK's e o NOK's
                        }

                    } else if (comando.equals("ei")) {

                        File image = new File("Client/stores/" + user_id + "/" + parametros);
                        if (!image.exists()) {
                            System.err.println("NOK");
                        } else {
                            out.writeObject(comando);// Escreve o comando
                            out.writeObject(parametros);// Escreve os parametros

                            List<String> domains = new ArrayList<>();
                            int numOfDomains = (int) in.readObject();// numero de dominios a que pertence
                            for (int i = 0; i < numOfDomains; i++) {
                                String domain = (String) in.readObject();// dominios a que pertence
                                domains.add(domain);
                            }

                            int domainWithoutKey = 0;
                            List<String> domainsWithoutKey = new ArrayList<>();
                            for (String domain : domains) { // Buscar dominios que ainda nao possui a chave
                                String domrec = "Client/stores/" + user_id + "/" + domain + "_Key.txt";
                                File f = new File(domrec);
                                if (!f.exists()) {
                                    // if (!keyStore.containsAlias(domain)) {
                                    domainsWithoutKey.add(domain);
                                    domainWithoutKey++;
                                }
                            }

                            out.writeObject(domainWithoutKey);// numero de dominios a que pertence mas nao tem a chave
                            for (String domain : domainsWithoutKey) { // Buscar dominios que ainda nao possui a chave
                                String domrec = "Client/stores/" + user_id + "/" + domain + "_Key.txt";
                                File f = new File(domrec);
                                if (!f.exists()) {
                                    // if (!keyStore.containsAlias(domain)) {
                                    out.writeObject(domain);// dominio que ainda nao possui a chave
                                    byte[] cypherKey = (byte[]) in.readObject();
                                    SecretKey secretKey = new SecretKeySpec(cypherKey, "AES");// chave cifrada
                                    byte[] domainKey = decifrarDomainKey(secretKey,
                                            (PrivateKey) keyStore.getKey(user_id, user_id.toCharArray()));
                                    // SecretKey dKey = new SecretKeySpec(domainKey, "AES");
                                    // keyStore.setKeyEntry(domain, dKey, domain.toCharArray(), null);
                                    // FileOutputStream fos = new FileOutputStream(keyStorePath);
                                    // keyStore.store(fos, keyStorePassword.toCharArray());
                                    FileOutputStream fos = new FileOutputStream(f);
                                    fos.write(domainKey);
                                    fos.close();
                                }
                            }

                            BufferedImage imagem = ImageIO.read(image);
                            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                            ImageIO.write(imagem, "jpg", byteArrayOutputStream);
                            byte[] imageBytes = byteArrayOutputStream.toByteArray();

                            for (String domain : domains) { // Enviar imagens cifradas
                                FileReader reader = new FileReader(
                                        "Client/stores/" + user_id + "/" + domain + "_Key.txt");
                                BufferedReader bufferedReader = new BufferedReader(reader);
                                byte[] k = bufferedReader.readLine().getBytes();
                                reader.close();
                                bufferedReader.close();
                                System.out.println("antes");
                                SecretKey dKey = new SecretKeySpec(k, "AES");
                                byte[] imangemCifradas = cifrarDados(dKey, imageBytes);
                                out.writeObject(domain);// dominio
                                out.writeObject(imangemCifradas);// imagem cifradas
                                out.writeObject("");
                                System.out.println("depois");
                            }

                            System.err.println((String) in.readObject());// Lê os OK's e o NOK's
                        }
                    } else if (comando.equals("ri")) {
                        out.writeObject(comando);// Escreve o comando
                        out.writeObject(parametros);// Escreve os parametros

                        Boolean validate = (Boolean) in.readObject();// validate
                        if (validate) {
                            String domainOfUserId = (String) in.readObject();// Dominio do user_dev_id
                            String domrec = "Client/stores/" + user_id + "/" + domainOfUserId + "_Key.txt";
                            File f = new File(domrec);
                            if (!f.exists()) {
                                // if (!keyStore.containsAlias(domainOfUserId)) {
                                out.writeObject(false);// tem ou nao tem chave
                                byte[] cypherKey = (byte[]) in.readObject();
                                SecretKey encDomainKey = new SecretKeySpec(cypherKey, "AES");// chave cifrada
                                byte[] domainKey = decifrarDomainKey(encDomainKey,
                                        (PrivateKey) keyStore.getKey(user_id, user_id.toCharArray()));
                                // SecretKey dKey = new SecretKeySpec(domainKey, "AES");
                                // keyStore.setKeyEntry(domainOfUserId, (SecretKey) dKey,
                                // domainOfUserId.toCharArray(), null);
                                // FileOutputStream fos = new FileOutputStream(keyStorePath);
                                // keyStore.store(fos, keyStorePassword.toCharArray());
                                FileOutputStream fos = new FileOutputStream(f);
                                fos.write(domainKey);
                                fos.close();
                            } else {
                                out.writeObject(true);// tem ou nao tem chave
                            }

                            byte[] imagemCifradaBytes = (byte[]) in.readObject();// imagem cifrada
                            String imageName = (String) in.readObject();// nome do ficheiro

                            FileReader reader = new FileReader(
                                    "Client/stores/" + user_id + "/" + domainOfUserId + "_Key.txt");
                            BufferedReader bufferedReader = new BufferedReader(reader);
                            byte[] k = bufferedReader.readLine().getBytes();
                            reader.close();
                            bufferedReader.close();

                            SecretKey dKey = new SecretKeySpec(k, "AES");

                            byte[] imagemDecifradaBytes = decifrarDados(dKey, imagemCifradaBytes);

                            ByteArrayInputStream bais = new ByteArrayInputStream(imagemDecifradaBytes);
                            BufferedImage imagemDecifrada = ImageIO.read(bais);

                            File outputFile = new File("Client/stores/" + user_id + "/" + imageName);
                            ImageIO.write(imagemDecifrada, "jpg", outputFile);

                            System.err.println((String) in.readObject());// Lê os OK's e o NOK's
                        } else {
                            System.err.println((String) in.readObject());// Lê os OK's e o NOK's
                        }

                        // Long imageSize = in.readLong();//tamanho da imagem
                        // System.err.println((String) in.readObject() + "," + imageSize + " (long),
                        // seguido de " + imageSize + " bytes de dados");// Lê os OK's e o NOK's
                        //
                        // String imageName = (String) in.readObject();//nome da imagem
                        //
                        // BufferedImage imagem = ImageIO.read(in);
                        // SecretKey domainKey = (SecretKey) in.readObject();
                        // File image = new File("Client/" + imageName);
                        // ImageIO.write(imagem, "jpg", image);
                        // System.err.print(in.readObject()); //força a leitura da imagem a terminar

                    } else {
                        if (comando.toLowerCase().equals("create") && parametros.equals(null)) {
                            System.err.println("Por favor inserir o comando corretamente");
                        } else {
                            out.writeObject(comando);// Escreve o comando
                            out.writeObject(parametros);// Escreve os parametros

                            System.out.println((String) in.readObject());// Lê os OK's e o NOK's
                        }
                    }
                }
            }
                

/*************************************************************************************************************************************/

        } catch (IOException | ClassNotFoundException | KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException | CertificateException | InvalidKeyException | SignatureException | NoSuchPaddingException | IllegalBlockSizeException | BadPaddingException e) {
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

                socket.close();

            } catch (IOException e) {
                e.printStackTrace();
            }

        }

    }

    /**
     * Devolve a chave de dominio cifrada com a chave publica do utilizador 4.2
     * @param key
     * @throws InvalidKeyException 
     * @throws NoSuchPaddingException 
     * @throws NoSuchAlgorithmException 
     * @throws IllegalBlockSizeException 
     */
    public static byte[] addUserDomainKey (SecretKey domainKey, PublicKey publicKey) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException, IllegalBlockSizeException {
        Cipher c = Cipher.getInstance("RSA");
        c.init(Cipher.WRAP_MODE, publicKey);
        return c.wrap(domainKey);
    }

    public static byte[] cifrarDados (SecretKey domainKey, byte[] data) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException {
        Cipher c = Cipher.getInstance("AES");
        c.init(Cipher.ENCRYPT_MODE, domainKey);
        return c.doFinal(data);
    }

    /**
     * Cifra os dados a enviar (imagem e/ou temperatura) com as chaves de todos os dominios aos quais o utilizador pertence e envia para os respetivos dominios 4.4
     * @param domainKeys
     * @param content
     * @return
     * @throws NoSuchAlgorithmException
     * @throws NoSuchPaddingException
     * @throws InvalidKeyException
     * @throws IllegalBlockSizeException
     * @throws BadPaddingException
     */
    public static List<byte[]> enviarDadosServer(SecretKey[] domainKeys, byte[] content) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, IllegalBlockSizeException, BadPaddingException {
        List<byte[]> contentToSend= new ArrayList<>(); // talvez fazer com um Map onde o nome do dominio é a key
        Cipher c = Cipher.getInstance("AES");
        for (SecretKey domainKey : domainKeys) {
            c.init(Cipher.ENCRYPT_MODE, domainKey);
            contentToSend.add(c.doFinal(content));
        }
        return contentToSend;
    }

    /**
     * Decifra o ficheiro que contem as temperaturas do dominio 4.3
     * @param domainKey
     * @param tempsCifradas
     * @return imagem decifrada
     * @throws InvalidKeyException
     * @throws NoSuchAlgorithmException
     * @throws NoSuchPaddingException
     * @throws IllegalBlockSizeException
     * @throws BadPaddingException
     */
    public static byte[] decifrarDados(SecretKey domainKey, byte[] tempsCifradas) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException {
        Cipher c = Cipher.getInstance("AES");
        c.init(Cipher.DECRYPT_MODE, domainKey);
        return c.doFinal(tempsCifradas);
    }

    /**
     * Transforma a imagem cifrada num array de bytes e decifra a imagem de um utilizador 4.3
     * @param domainKey
     * @param imagemCifrada
     * @return
     * @throws IOException
     * @throws NoSuchAlgorithmException
     * @throws NoSuchPaddingException
     * @throws InvalidKeyException
     * @throws IllegalBlockSizeException
     * @throws BadPaddingException
     */
    public static BufferedImage decifrarImagem(SecretKey domainKey, byte[] imagemCifrada) throws IOException, NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, IllegalBlockSizeException, BadPaddingException {
        ByteArrayOutputStream baos1 = new ByteArrayOutputStream();
        //ImageIO.write(imagemCifrada, "jpg", baos1);
        byte[] bytesImagemCifrada = baos1.toByteArray();

        Cipher c = Cipher.getInstance("AES");
        c.init(Cipher.DECRYPT_MODE, domainKey);

        ByteArrayInputStream inStreambj = new ByteArrayInputStream(c.doFinal(bytesImagemCifrada)); 
        
        return ImageIO.read(inStreambj);
    }

    /**
     * Envia a assinatura do cliente 4.2.1
     * @param nonce
     * @param privateKey
     * @param out
     * @throws SignatureException
     * @throws InvalidKeyException
     * @throws NoSuchAlgorithmException
     * @throws IOException
     */
    public static void isRegistered(long nonce, PrivateKey privateKey, ObjectOutputStream out) throws SignatureException, InvalidKeyException, NoSuchAlgorithmException, IOException {
        Signature s = Signature.getInstance("MD5withRSA");
        s.initSign(privateKey);
        byte[] buf = longToBytes(nonce);
        s.update(buf);
        out.writeObject(s.sign());
    }

    /**
     * Envia o nonce com a assinatura do cliente e o seu certificado 4.2.1
     * @param nonce
     * @param privateKey
     * @param cert
     * @param out
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeyException
     * @throws SignatureException
     * @throws IOException
     */
    public static void isNotRegistered(String user_id, long nonce, PrivateKey privateKey, Certificate cert, ObjectOutputStream out) throws NoSuchAlgorithmException, InvalidKeyException, SignatureException, IOException {
        Signature s = Signature.getInstance("MD5withRSA");
        s.initSign(privateKey);
        byte[] buf = longToBytes(nonce);
        s.update(buf);
        out.writeObject(nonce);
        out.writeObject(s.sign());
        String filePath = "Client/stores/"+ user_id + "/" + user_id + "Cer.cer";
        File file = new File(filePath);
        out.writeObject(file.length());

		FileInputStream fileInputStream = new FileInputStream(file);
        
		byte[] buffer = new byte[4*1024];
		int bytesRead;
		while ((bytesRead = fileInputStream.read(buffer)) != -1) {
			out.write(buffer, 0, bytesRead);
		}
		fileInputStream.close();

        out.writeObject("Registado");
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

    public static void c2fa(String user_id, ObjectOutputStream out, ObjectInputStream in) throws IOException, ClassNotFoundException {
        Scanner scanner = new Scanner(System.in);
        //System.out.println("Por favor introduza o seu email para enviar o codigo de autenticacao");
        //String email = scanner.nextLine();
        out.writeObject(user_id);//email
        System.err.println("Introduza o codigo enviado pelo servidor:");
        int codigo = scanner.nextInt();
        out.writeObject(codigo);//codigo

        boolean c2FAvalid = (boolean) in.readObject();
        if (c2FAvalid) {
            System.err.println("Autenticação concluida");
        }
        else {
            System.err.println("Codigo invalido");
        }
    }

    public static Certificate loadCertificate(File filePath) throws CertificateException, IOException {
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

    public static void atestar(long nonce, ObjectOutputStream out) throws IOException, NoSuchAlgorithmException {
        byte[] nonceBytes = longToBytes(nonce);
        File exe = new File("Client/IoTDevice.class");
        FileInputStream in = new FileInputStream(exe);
		byte[] exeBytes = in.readAllBytes();
		in.close();
        //byte[] exeBytes = Files.readAllBytes(exe.toPath());

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputStream.write(nonceBytes);
        outputStream.write(exeBytes);
        byte[] concatenatedBytes = outputStream.toByteArray();
        outputStream.close();

        byte[] calculatedHash = calculateHash(concatenatedBytes);
        out.writeObject(calculatedHash);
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

    public static byte[] decifrarDomainKey(SecretKey encDomainKey, PrivateKey pk) throws NoSuchAlgorithmException, IOException, NoSuchPaddingException, InvalidKeyException, IllegalBlockSizeException {
        Cipher c = Cipher.getInstance("RSA");
        c.init(Cipher.UNWRAP_MODE, pk);
        return c.unwrap(encDomainKey.getEncoded(), "DESede", Cipher.SECRET_KEY).getEncoded();
    }

    private static void writeSaltAndIterationsToFile(byte[] salt, int iterations, String user_id) {
        try {
            // Abre um FileWriter para escrever no arquivo
            FileOutputStream writerS = new FileOutputStream("Client/stores/"+ user_id + "/"+"Salt"+user_id+".txt");
            FileWriter writer = new FileWriter("Client/stores/"+ user_id + "/"+"Ite"+user_id+".txt");

            // Escreve o salt e as iterações no arquivo

            writerS.write(salt);
            //writer.write("Salt: " + Base64.getEncoder().encodeToString(salt) + "\n");
            writer.write(iterations + "\n");

            // Fecha o FileWriter
            writer.close();
            writerS.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static List<Object> readSaltAndIterationsFromFile(String user_id) {
        String[] saltAndIte = new String[2];
        List<Object> a =new ArrayList<>();
        try {

            // Abre um FileReader para ler o arquivo
            FileReader reader = new FileReader("Client/stores/"+ user_id + "/"+"Ite"+user_id+".txt");
            BufferedReader bufferedReader = new BufferedReader(reader);
            FileInputStream bufferedReaderSalt = new FileInputStream("Client/stores/"+ user_id + "/"+"Salt"+user_id+".txt");

            // Lê o salt e as iterações do arquivo
            a.add(bufferedReaderSalt.readAllBytes());
            a.add(bufferedReader.readLine());

            // Extrai o salt e as iterações dos strings lidos
            //String[] saltParts = saltLine.split(": ");
            //salt = Base64.getDecoder().decode(saltParts[1]);
//
            //String[] iterationsParts = iterationsLine.split(": ");
            //saltAndIte[1] = iterationsParts[1];

            // Fecha o FileReader
            reader.close();
            bufferedReaderSalt.close();

        } catch (IOException e) {
            e.printStackTrace();
        }

        return a;
    }

}
