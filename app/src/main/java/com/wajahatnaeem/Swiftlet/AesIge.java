package com.wajahatnaeem.Swiftlet;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/** AES-256-IGE (MTProto) on top of the platform's AES, called from Python. */
public final class AesIge {
    private AesIge() {}

    public static byte[] crypt(byte[] data, byte[] key, byte[] iv, boolean encrypt) throws Exception {
        Cipher aes = Cipher.getInstance("AES/ECB/NoPadding");
        aes.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"));
        byte[] out = new byte[data.length];
        byte[] prevOut = new byte[16];
        byte[] prevIn = new byte[16];
        System.arraycopy(iv, encrypt ? 0 : 16, prevOut, 0, 16);
        System.arraycopy(iv, encrypt ? 16 : 0, prevIn, 0, 16);
        byte[] in = new byte[16];
        byte[] block = new byte[16];
        for (int pos = 0; pos + 16 <= data.length; pos += 16) {
            for (int i = 0; i < 16; i++) in[i] = (byte) (data[pos + i] ^ prevOut[i]);
            aes.doFinal(in, 0, 16, block, 0);
            for (int i = 0; i < 16; i++) out[pos + i] = (byte) (block[i] ^ prevIn[i]);
            System.arraycopy(out, pos, prevOut, 0, 16);
            System.arraycopy(data, pos, prevIn, 0, 16);
        }
        return out;
    }
}
