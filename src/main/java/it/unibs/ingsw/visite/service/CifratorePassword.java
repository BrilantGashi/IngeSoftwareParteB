package it.unibs.ingsw.visite.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash delle password con PBKDF2-HMAC-SHA256 e sale casuale.
 * Formato memorizzato: {@code pbkdf2-sha256$<iterazioni>$<sale base64>$<hash base64>}:
 * le iterazioni sono salvate insieme all'hash, così possono essere aumentate in futuro
 * senza invalidare le password esistenti.
 */
public final class CifratorePassword {

    public static final int ITERAZIONI_PREDEFINITE = 120_000;

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final String PREFISSO = "pbkdf2-sha256";
    private static final int BYTE_SALE = 16;
    private static final int BIT_HASH = 256;

    private final int iterazioni;
    private final SecureRandom random = new SecureRandom();

    public CifratorePassword() {
        this(ITERAZIONI_PREDEFINITE);
    }

    /** Un numero basso di iterazioni è utile solo nei test, per non rallentarli. */
    public CifratorePassword(int iterazioni) {
        if (iterazioni < 1) {
            throw new IllegalArgumentException("iterazioni < 1");
        }
        this.iterazioni = iterazioni;
    }

    /** @pre password non vuota */
    public String cifra(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("password vuota");
        }
        byte[] sale = new byte[BYTE_SALE];
        random.nextBytes(sale);
        byte[] hash = deriva(password, sale, iterazioni, BIT_HASH);
        Base64.Encoder base64 = Base64.getEncoder().withoutPadding();
        return PREFISSO + "$" + iterazioni + "$" + base64.encodeToString(sale) + "$" + base64.encodeToString(hash);
    }

    /** Confronto in tempo costante; un hash malformato non corrisponde a nessuna password. */
    public boolean verifica(String password, String memorizzato) {
        if (password == null || password.isEmpty() || memorizzato == null) {
            return false;
        }
        String[] parti = memorizzato.split("\\$");
        if (parti.length != 4 || !PREFISSO.equals(parti[0])) {
            return false;
        }
        try {
            int iter = Integer.parseInt(parti[1]);
            byte[] sale = Base64.getDecoder().decode(parti[2]);
            byte[] atteso = Base64.getDecoder().decode(parti[3]);
            if (iter < 1 || atteso.length == 0) {
                return false;
            }
            return MessageDigest.isEqual(atteso, deriva(password, sale, iter, atteso.length * 8));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] deriva(String password, byte[] sale, int iterazioni, int bit) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), sale, iterazioni, bit);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITMO + " non disponibile", e);
        } finally {
            spec.clearPassword();
        }
    }
}
