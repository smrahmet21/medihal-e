package com.medihale;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Sifre {

    private static final int TUR = 120_000;

    private Sifre() {
    }

    public static String ozetle(String sifre) {
        byte[] tuz = new byte[16];
        new SecureRandom().nextBytes(tuz);
        return kodla(tuz) + ":" + kodla(hesapla(sifre, tuz));
    }

    public static boolean dogruMu(String sifre, String ozet) {
        String[] parca = ozet.split(":");
        byte[] tuz = Base64.getDecoder().decode(parca[0]);
        return MessageDigest.isEqual(Base64.getDecoder().decode(parca[1]), hesapla(sifre, tuz));
    }

    private static byte[] hesapla(String sifre, byte[] tuz) {
        try {
            PBEKeySpec ayar = new PBEKeySpec(sifre.toCharArray(), tuz, TUR, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(ayar).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String kodla(byte[] veri) {
        return Base64.getEncoder().encodeToString(veri);
    }
}
