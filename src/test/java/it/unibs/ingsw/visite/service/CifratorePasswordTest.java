package it.unibs.ingsw.visite.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CifratorePasswordTest {

    private final CifratorePassword cifratore = new CifratorePassword(1_000);

    @Test
    void verificaSoloLaPasswordGiusta() {
        String hash = cifratore.cifra("segreta");
        assertTrue(hash.startsWith("pbkdf2-sha256$1000$"));
        assertTrue(cifratore.verifica("segreta", hash));
        assertFalse(cifratore.verifica("Segreta", hash));
        assertFalse(cifratore.verifica("", hash));
        assertFalse(cifratore.verifica(null, hash));
    }

    @Test
    void ogniHashHaUnSaleDiverso() {
        assertNotEquals(cifratore.cifra("segreta"), cifratore.cifra("segreta"));
    }

    @Test
    void unHashCreatoConAltreIterazioniRestaVerificabile() {
        String vecchio = new CifratorePassword(10).cifra("segreta");
        assertTrue(cifratore.verifica("segreta", vecchio));
    }

    @Test
    void unHashMalformatoNonCorrispondeANessunaPassword() {
        for (String malformato : new String[]{null, "", "segreta", "md5$1$abc$def", "pbkdf2-sha256$x$abc$def",
                "pbkdf2-sha256$0$abc$def", "pbkdf2-sha256$10$***$def", "pbkdf2-sha256$10$abc$"}) {
            assertFalse(cifratore.verifica("segreta", malformato), String.valueOf(malformato));
        }
        assertThrows(IllegalArgumentException.class, () -> cifratore.cifra(""));
        assertThrows(IllegalArgumentException.class, () -> new CifratorePassword(0));
    }
}
