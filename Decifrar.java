import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEParameterSpec;

public class Decifrar {
    public static void main(String[] args) throws NoSuchAlgorithmException, CertificateException, IOException, KeyStoreException, UnrecoverableKeyException, NoSuchPaddingException, InvalidKeyException, InvalidAlgorithmParameterException, IllegalBlockSizeException, BadPaddingException {
        String keyStorePassword = "server";
        String keyStorePath = "Server/stores/myKeys";
        KeyStore keyStore = KeyStore.getInstance("JCEKS");
        FileInputStream kfile = new FileInputStream(keyStorePath);
        keyStore.load(kfile, keyStorePassword.toCharArray());
        String passCypher = "server";
        String fileName = "Server/users.txt";
        SecretKey key = (SecretKey) keyStore.getKey("ServerSecKey", passCypher.toCharArray());

        Cipher cipher = Cipher.getInstance("PBEWithHmacSHA256AndAES_128");
		byte[] salt = { (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		byte[] iv = { (byte) 0xd3, (byte) 0x45, (byte) 0xb7, (byte) 0x37, (byte) 0x78, (byte) 0x8a, (byte) 0xcd, (byte) 0x2e, (byte) 0xc9, (byte) 0x36, (byte) 0x78, (byte) 0x99, (byte) 0x52, (byte) 0x3e, (byte) 0xea, (byte) 0xf2 };
		PBEParameterSpec paramSpec = new PBEParameterSpec(salt, 20, new IvParameterSpec(iv));
        cipher.init(Cipher.DECRYPT_MODE, key, paramSpec);

        // Read the encrypted contents of the file and decrypt them
        FileInputStream fis = new FileInputStream(fileName);
        byte[] input = new byte[fis.available()];
        fis.read(input);
        fis.close();
        byte[] decryptedData = cipher.doFinal(input);

        // Write the decrypted data back to the file
        FileOutputStream fos = new FileOutputStream(fileName);
        fos.write(decryptedData);
        fos.close();
		System.out.println("Decifrou");
    }
}
