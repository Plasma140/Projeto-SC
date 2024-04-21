package Client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.file.Files;
import java.security.InvalidKeyException;
import java.security.KeyManagementException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.KeyStore.SecretKeyEntry;
import java.security.KeyStoreException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.spec.InvalidKeySpecException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.imageio.ImageIO;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

public class IoTDevice {

    private static String keyStoreName;
    private static String truststoreName;
    
    public static void main(String[] args) {  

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
            String keyStorePath = "Client/stores/" + keyStoreName;
            File keyStoreFile = new File(keyStorePath);
            KeyStore keyStore = KeyStore.getInstance("JCEKS");
            FileInputStream kfile = new FileInputStream(keyStoreFile);
            keyStore.load(kfile, keyStorePassword.toCharArray());
            
            // Configura o gerenciador de chaves para o SSLContext //
            KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            keyManagerFactory.init(keyStore, keyStorePassword.toCharArray());
            
            // Configura o truststore para o cliente //
            String trustStorePath = "Client/stores/" + truststoreName;
            File truthStorFile = new File(trustStorePath);
            KeyStore trustStore = KeyStore.getInstance("JCEKS");
            FileInputStream tFile = new FileInputStream(truthStorFile);
            trustStore.load(tFile, keyStorePassword.toCharArray());
            
            // Configura o gerenciador de trust para o SSLContext //
            TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trustManagerFactory.init(trustStore);
            
            // Configura o contexto SSL //
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(keyManagerFactory.getKeyManagers(), trustManagerFactory.getTrustManagers(), null);
            
            // Cria o socket SSL //
            SSLSocketFactory socketFactory = sslContext.getSocketFactory();
            cSoc = (SSLSocket) socketFactory.createSocket(ip, port);
            
            ObjectInputStream in = new ObjectInputStream(cSoc.getInputStream());
            ObjectOutputStream out = new ObjectOutputStream(cSoc.getOutputStream());
            
            //System.err.println("Introduzir Username");
            //user = sc.nextLine();
            //System.err.println("Introduzir Password");
            //pass = sc.nextLine();

            File cerFile = new File("Client/stores/" + user_id + "Cer.cer");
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
            System.out.println("chegouuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuu");

            c2fa(out, in);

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
                System.err.println("Comandos disponiveis");
                System.err.println("- CREATE <dm> # Criar domínio - utilizador é Owner");
                System.err.println("- ADD <user1> <dm> # Adicionar utilizador <user1> ao domínio <dm>");
                System.err.println("- RD <dm> # Registar o Dispositivo atual no domínio <dm>");
                System.err.println("- ET <float> # Enviar valor <float> de Temperatura para o servidor.");
                System.err.println("- EI <filename.jpg> # Enviar Imagem <filename.jpg> para o servidor.");
                System.err.println("- RT <dm> # Receber as últimas medições de Temperatura de cada dispositivo do domínio <dm>, desde que o utilizador tenha permissões.");
                System.err.println("- RI <user-id>:<dev_id> # Receber o ficheiro Imagem do dispositivo <user-id>:<dev_id> do servidor, desde que o utilizador tenha permissões.");
                
                while (!sc.hasNextLine()) {
                    // Espera até que uma nova linha esteja disponível
                }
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
                        SecretKey domainKey = (SecretKey) in.readObject(); //////////// FALTA DO LADO DO SERVER ////////////
                        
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
                    SecretKey domainKey = (SecretKey) in.readObject(); //////////// FALTA DO LADO DO SERVER ////////////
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
                

/*************************************************************************************************************************************/

        } catch (IOException | ClassNotFoundException | KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException | CertificateException | KeyManagementException | InvalidKeyException | SignatureException e) {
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
     * Cria uma chave de dominio 4.1
     * @param pass
     * @param salt
     * @param iterations
     * @ensures o dominio foi criado
     * @return a chave de dominio
     * @throws IOException
     * @throws NoSuchAlgorithmException
     * @throws InvalidKeySpecException
     */
    public static SecretKey createDomainKey(String pass, byte[] salt, int iterations) throws IOException, NoSuchAlgorithmException, InvalidKeySpecException {
        PBEKeySpec keySpec = new PBEKeySpec(pass.toCharArray(), salt, 20); // pass, salt, iterations
        SecretKeyFactory kf = SecretKeyFactory.getInstance("PBEWithHmacSHA256AndAES_128");
        return kf.generateSecret(keySpec);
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
        Cipher c = Cipher.getInstance("PBEWithHmacSHA256AndAES_128");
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
    public static byte[] decifrarTemp(SecretKey domainKey, byte[] tempsCifradas) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchPaddingException, IllegalBlockSizeException, BadPaddingException {
        Cipher c = Cipher.getInstance("RSA");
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
    public static BufferedImage decifrarImagem(SecretKey domainKey, BufferedImage imagemCifrada, String imageName) throws IOException, NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, IllegalBlockSizeException, BadPaddingException {
        ByteArrayOutputStream baos1 = new ByteArrayOutputStream();
        ImageIO.write(imagemCifrada, "jpg", baos1);
        byte[] bytesImagemCifrada = baos1.toByteArray();

        Cipher c = Cipher.getInstance("RSA");
        c.init(Cipher.DECRYPT_MODE, domainKey);

        ByteArrayInputStream inStreambj = new ByteArrayInputStream(c.doFinal(bytesImagemCifrada)); 
        
        return ImageIO.read(inStreambj);
    }

    public static void pedirPublicKey(String dev_id) {

    }

    /**
     * Guarda a chave de dominio
     * @param key
     * @param alias
     * @param password
     * @throws KeyStoreException
     * @throws NoSuchAlgorithmException
     * @throws CertificateException
     * @throws IOException
     */
    public static void storeSecKey(SecretKey domainKey, String alias, char[] password) throws KeyStoreException, NoSuchAlgorithmException, CertificateException, IOException {
        KeyStore ks = KeyStore.getInstance("JCEKS");
        FileInputStream fis = new FileInputStream(keyStoreName);
        ks.load(fis, password);
        FileOutputStream fos = new FileOutputStream(keyStoreName);
        ks.store(fos, password);
        ks.setKeyEntry(alias, domainKey, password, null);
        fis.close();
        fos.close();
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
        String filePath = "Client/stores/" + user_id + "Cer.cer";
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

    public static void c2fa(ObjectOutputStream out, ObjectInputStream in) throws IOException, ClassNotFoundException {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Por favor introduza o seu email para enviar o codigo de autenticacao");
        String email = scanner.nextLine();
        out.writeObject(email);
        System.err.println("Introduza o codigo enviado pelo servidor:");
        int codigo = scanner.nextInt();
        scanner.close();
        out.writeObject(codigo);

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
        byte[] exeBytes = Files.readAllBytes(exe.toPath());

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

}
