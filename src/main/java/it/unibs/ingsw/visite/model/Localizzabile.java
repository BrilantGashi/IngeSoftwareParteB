package it.unibs.ingsw.visite.model;

/**
 * Oggetto che sa descriversi tramite una chiave dei file di messaggi (più eventuali argomenti),
 * così che la View possa mostrarlo nella lingua scelta dall'utente.
 * Il modello non conosce le lingue: espone solo chiavi, la traduzione è compito dello strato i18n.
 */
public interface Localizzabile {

    /** @return la chiave del messaggio, ad esempio {@code "err.campo.obbligatorio"} */
    String chiave();

    /** @return gli argomenti da sostituire nei segnaposto {@code {0}}, {@code {1}}, ... */
    default Object[] argomenti() {
        return new Object[0];
    }
}
