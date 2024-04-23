import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.security.spec.InvalidKeySpecException;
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

public class Cifrar {
    public static void main(String[] args) throws KeyStoreException, NoSuchAlgorithmException, CertificateException, IOException, UnrecoverableKeyException, NoSuchPaddingException, InvalidKeyException, InvalidAlgorithmParameterException, IllegalBlockSizeException, BadPaddingException, InvalidKeySpecException {
        File saltIte = new File("Server/stores/usersKeySaltIte.txt");
        Scanner scs = new Scanner(saltIte);
        int iterations = 500;
        byte[] salt = new byte[8];
		byte[] iv = new byte[16];
        //String keyStorePassword = "server";
        //String keyStorePath = "Server/stores/myKeys";
        //KeyStore keyStore = KeyStore.getInstance("JCEKS");
        //FileInputStream kfile = new FileInputStream(keyStorePath);
        //keyStore.load(kfile, keyStorePassword.toCharArray());
        String passCypher = "server";
        String fileName = "Server/users.txt";
        //SecretKey key = (SecretKey) keyStore.getKey("ServerSecKey", passCypher.toCharArray());

        String[] satlAndIte = readSaltAndIterationsFromFile();
        salt = satlAndIte[0].getBytes();
        iterations = Integer.parseInt(satlAndIte[1]);
		iv = satlAndIte[2].getBytes();

        PBEKeySpec keySpec = new PBEKeySpec(passCypher.toCharArray(), salt, iterations); // pass, salt, iterations
		SecretKeyFactory kf = SecretKeyFactory.getInstance("PBEWithHmacSHA256AndAES_128");
		SecretKey key = kf.generateSecret(keySpec);

        // Initialize Cipher with the SecretKey
        Cipher c = Cipher.getInstance("PBEWithHmacSHA256AndAES_128");
        //byte[] salt = { (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		//byte[] iv = { (byte) 0xd3, (byte) 0x45, (byte) 0xb7, (byte) 0x37, (byte) 0x78, (byte) 0x8a, (byte) 0xcd, (byte) 0x2e, (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		PBEParameterSpec paramSpec = new PBEParameterSpec(salt, iterations, new IvParameterSpec(iv));
		c.init(Cipher.ENCRYPT_MODE, key, paramSpec);

		// Read the contents of the file and encrypt them
        FileInputStream fis = new FileInputStream(fileName);
        byte[] input = new byte[fis.available()];
		fis.read(input);
        fis.close();
        byte[] encryptedData = c.doFinal(input);

		// Write the encrypted data back to the file
        FileOutputStream fos = new FileOutputStream(fileName);
        fos.write(encryptedData);
        fos.close();
    }
    private static String[] readSaltAndIterationsFromFile() {
        String[] saltAndIte = new String[3];
        try {

            // Abre um FileReader para ler o arquivo
            FileReader reader = new FileReader("Server/stores/usersKeySaltIte.txt");
            BufferedReader bufferedReader = new BufferedReader(reader);

            // Lê o salt e as iterações do arquivo
            String saltLine = bufferedReader.readLine();
            String iterationsLine = bufferedReader.readLine();
            String ivLine = bufferedReader.readLine();

            // Extrai o salt e as iterações dos strings lidos
            String[] saltParts = saltLine.split(": ");
            saltAndIte[0] = saltParts[1];

            String[] iterationsParts = iterationsLine.split(": ");
            saltAndIte[1] = iterationsParts[1];

            String [] ivParts = ivLine.split(": ");
			saltAndIte[2] = ivParts[1];

            // Fecha o FileReader
            reader.close();

        } catch (IOException e) {
            e.printStackTrace();
        }

        return saltAndIte;
    }
}
