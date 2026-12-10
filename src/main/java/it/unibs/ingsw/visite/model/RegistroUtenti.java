package it.unibs.ingsw.visite.model;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Registro di tutti gli utenti, indicizzati per username (unico, senza distinzione maiuscole/minuscole). */
public final class RegistroUtenti {

    private final Map<String, Utente> perUsername = new LinkedHashMap<>();

    public Optional<Utente> trova(String username) {
        return Optional.ofNullable(perUsername.get(Validazione.normalizzaUsername(username)));
    }

    public boolean esiste(String username) {
        return perUsername.containsKey(Validazione.normalizzaUsername(username));
    }

    /** @throws EccezioneDominio se lo username è già usato da un altro utente (anche disattivato) */
    public void verificaUsernameLibero(String username) {
        if (esiste(username)) {
            throw new EccezioneDominio("err.username.gia_in_uso", Validazione.normalizzaUsername(username));
        }
    }

    /** @post esiste(utente.username()) */
    public void aggiungi(Utente utente) {
        Objects.requireNonNull(utente, "utente");
        verificaUsernameLibero(utente.username());
        perUsername.put(utente.username(), utente);
        assert esiste(utente.username());
    }

    public List<Utente> tutti() {
        return List.copyOf(perUsername.values());
    }

    public <T extends Utente> List<T> diTipo(Class<T> tipo) {
        return perUsername.values().stream()
                .filter(tipo::isInstance)
                .map(tipo::cast)
                .sorted(Comparator.comparing(Utente::username))
                .toList();
    }

    public List<Volontario> volontari() {
        return diTipo(Volontario.class);
    }

    public List<Volontario> volontariAttivi() {
        return volontari().stream().filter(Volontario::attivo).toList();
    }

    public List<Fruitore> fruitori() {
        return diTipo(Fruitore.class);
    }

    public List<Configuratore> configuratori() {
        return diTipo(Configuratore.class);
    }

    public boolean vuoto() {
        return perUsername.isEmpty();
    }
}
