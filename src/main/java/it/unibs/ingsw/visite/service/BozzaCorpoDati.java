package it.unibs.ingsw.visite.service;

import it.unibs.ingsw.visite.model.AmbitoTerritoriale;
import it.unibs.ingsw.visite.model.Comune;
import it.unibs.ingsw.visite.model.DatiTipoVisita;
import it.unibs.ingsw.visite.model.EccezioneDominio;
import it.unibs.ingsw.visite.model.Indirizzo;
import it.unibs.ingsw.visite.model.Luogo;
import it.unibs.ingsw.visite.model.Sistema;
import it.unibs.ingsw.visite.model.TipoVisita;
import it.unibs.ingsw.visite.model.Utente;
import it.unibs.ingsw.visite.model.Validazione;
import it.unibs.ingsw.visite.model.Volontario;
import it.unibs.ingsw.visite.persistence.Persistenza;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Unità di lavoro per aggiungere elementi al corpo dati (luoghi, tipi di visita, volontari).
 * <p>
 * Ogni elemento viene validato nel momento in cui viene aggiunto alla bozza, sia rispetto al sistema
 * sia rispetto agli altri elementi della bozza: l'utente scopre subito un titolo duplicato o un conflitto
 * di orario, non alla fine. Alla conferma ({@link ServizioCorpoDati}) tutto viene salvato in un'unica
 * transazione e solo allora registrato nel modello in memoria. Una bozza può essere confermata una sola volta.
 */
public final class BozzaCorpoDati {

    private record Associazione(TipoVisita tipo, Volontario volontario) {
    }

    private final Sistema sistema;
    private final CifratorePassword cifratore;
    private final AmbitoTerritoriale ambito;
    private final boolean ambitoNuovo;
    private final boolean cambioPasswordVolontari;

    private final Map<String, Volontario> nuoviVolontari = new LinkedHashMap<>();
    private final List<Luogo> nuoviLuoghi = new ArrayList<>();
    private final List<TipoVisita> nuoviTipi = new ArrayList<>();
    private final List<Associazione> nuoveAssociazioni = new ArrayList<>();

    BozzaCorpoDati(Sistema sistema, CifratorePassword cifratore, AmbitoTerritoriale ambito,
                   boolean ambitoNuovo, boolean cambioPasswordVolontari) {
        this.sistema = sistema;
        this.cifratore = cifratore;
        this.ambito = ambito;
        this.ambitoNuovo = ambitoNuovo;
        this.cambioPasswordVolontari = cambioPasswordVolontari;
    }

    public AmbitoTerritoriale ambito() {
        return ambito;
    }

    boolean ambitoNuovo() {
        return ambitoNuovo;
    }

    /** @throws EccezioneDominio se il comune non fa parte dell'ambito territoriale */
    public Comune comune(String nome) {
        return ambito.comune(nome)
                .orElseThrow(() -> new EccezioneDominio("err.luogo.comune_fuori_ambito", nome, ambito.provincia()));
    }

    // ------------------------------------------------------------------ luoghi e tipi

    public Luogo nuovoLuogo(String nome, String descrizione, Indirizzo indirizzo) {
        if (!ambito.contiene(indirizzo.comune())) {
            throw new EccezioneDominio("err.luogo.comune_fuori_ambito", indirizzo.comune().nome(), ambito.provincia());
        }
        Luogo luogo = new Luogo(0, nome, descrizione, indirizzo, true);
        sistema.corpoDati().verificaNuovoLuogo(luogo, nuoviLuoghi);
        nuoviLuoghi.add(luogo);
        return luogo;
    }

    /** @param luogo un luogo nuovo di questa bozza oppure un luogo attivo del sistema */
    public TipoVisita nuovoTipo(Luogo luogo, DatiTipoVisita dati) {
        boolean luogoValido = nuoviLuoghi.contains(luogo) || sistema.corpoDati().luoghiAttivi().contains(luogo);
        if (!luogoValido) {
            throw new IllegalArgumentException("luogo non utilizzabile: " + luogo);
        }
        TipoVisita tipo = new TipoVisita(0, luogo, dati, true);
        sistema.corpoDati().verificaNuovoTipo(tipo, nuoviTipi);
        nuoviTipi.add(tipo);
        return tipo;
    }

    // ------------------------------------------------------------------ volontari

    /** Volontari che si possono associare a un tipo: quelli attivi del sistema e quelli nuovi della bozza. */
    public List<Volontario> volontariDisponibili() {
        return Stream.concat(sistema.utenti().volontariAttivi().stream(), nuoviVolontari.values().stream())
                .sorted(Comparator.comparing(Volontario::username))
                .toList();
    }

    /** Crea l'account di un nuovo volontario: lo username non deve essere già in uso. */
    public Volontario nuovoVolontario(String username, String passwordIniziale) {
        String u = verificaNuovoUsername(username);
        String password = passwordIniziale == null || passwordIniziale.isBlank() ? u : passwordIniziale;
        Validazione.password(password);
        Volontario volontario = new Volontario(0, u, cifratore.cifra(password), true, cambioPasswordVolontari);
        nuoviVolontari.put(u, volontario);
        return volontario;
    }

    /**
     * Verifica che lo username di un nuovo volontario sia ben formato e non ancora usato,
     * né nel sistema né nella bozza.
     *
     * @return lo username normalizzato
     */
    public String verificaNuovoUsername(String username) {
        String u = Validazione.username(username);
        if (nuoviVolontari.containsKey(u)) {
            throw new EccezioneDominio("err.username.gia_in_uso", u);
        }
        sistema.utenti().verificaUsernameLibero(u);
        return u;
    }

    /**
     * Volontario indicato per username: se esiste già (nel sistema o nella bozza) viene riutilizzato,
     * altrimenti viene creato con la password iniziale indicata (o, se assente, uguale allo username).
     */
    public Volontario volontario(String username, String passwordIniziale) {
        String u = Validazione.username(username);
        Volontario pendente = nuoviVolontari.get(u);
        if (pendente != null) {
            return pendente;
        }
        Optional<Utente> esistente = sistema.utenti().trova(u);
        if (esistente.isPresent()) {
            if (esistente.get() instanceof Volontario v && v.attivo()) {
                return v;
            }
            throw new EccezioneDominio("err.username.gia_in_uso", u);
        }
        return nuovoVolontario(u, passwordIniziale);
    }

    public boolean nuovo(Volontario volontario) {
        return nuoviVolontari.containsValue(volontario);
    }

    /**
     * Associa un volontario a un tipo di visita (nuovo della bozza o già attivo).
     * L'associazione resta nella bozza: il tipo di visita viene modificato solo alla conferma.
     */
    public void associa(TipoVisita tipo, Volontario volontario) {
        if (!nuoviTipi.contains(tipo) && !sistema.corpoDati().tipiAttivi().contains(tipo)) {
            throw new IllegalArgumentException("tipo di visita non utilizzabile: " + tipo);
        }
        boolean volontarioValido = nuoviVolontari.containsValue(volontario)
                || sistema.utenti().volontariAttivi().contains(volontario);
        if (!volontarioValido) {
            throw new IllegalArgumentException("volontario non utilizzabile: " + volontario);
        }
        if (associato(tipo, volontario)) {
            throw new EccezioneDominio("err.tipo.volontario_gia_associato", volontario.username(), tipo.titolo());
        }
        nuoveAssociazioni.add(new Associazione(tipo, volontario));
    }

    /** Vero se il volontario è già associato al tipo, nel sistema o in questa bozza. */
    public boolean associato(TipoVisita tipo, Volontario volontario) {
        return tipo.haVolontario(volontario) || nuoveAssociazioni.contains(new Associazione(tipo, volontario));
    }

    /** Volontari del tipo di visita tenendo conto delle associazioni della bozza, in ordine di username. */
    public List<Volontario> volontariDi(TipoVisita tipo) {
        return Stream.concat(tipo.volontari().stream(),
                        nuoveAssociazioni.stream().filter(a -> a.tipo() == tipo).map(Associazione::volontario))
                .filter(Volontario::attivo)
                .sorted(Comparator.comparing(Volontario::username))
                .toList();
    }

    // ------------------------------------------------------------------ punti di ripristino

    /** Punto di ripristino: quanti elementi di ogni genere conteneva la bozza. */
    public record Punto(int luoghi, int tipi, int volontari, int associazioni) {
    }

    public Punto punto() {
        return new Punto(nuoviLuoghi.size(), nuoviTipi.size(), nuoviVolontari.size(), nuoveAssociazioni.size());
    }

    /**
     * Scarta tutto ciò che è stato aggiunto dopo il punto indicato (es. un luogo lasciato a metà).
     * È esatto perché la bozza si limita ad accumulare: nessun oggetto preesistente viene modificato.
     *
     * @pre il punto è stato preso da questa bozza e non è successivo allo stato attuale
     */
    public void ripristina(Punto punto) {
        tronca(nuoviLuoghi, punto.luoghi());
        tronca(nuoviTipi, punto.tipi());
        tronca(nuoveAssociazioni, punto.associazioni());
        List<String> volontari = new ArrayList<>(nuoviVolontari.keySet());
        if (punto.volontari() > volontari.size()) {
            throw new IllegalArgumentException("punto di ripristino non valido: " + punto);
        }
        volontari.subList(punto.volontari(), volontari.size()).forEach(nuoviVolontari::remove);
    }

    private static void tronca(List<?> lista, int dimensione) {
        if (dimensione > lista.size()) {
            throw new IllegalArgumentException("punto di ripristino non valido");
        }
        lista.subList(dimensione, lista.size()).clear();
    }

    // ------------------------------------------------------------------ riepilogo e conferma

    public List<Luogo> nuoviLuoghi() {
        return List.copyOf(nuoviLuoghi);
    }

    public List<TipoVisita> nuoviTipi() {
        return List.copyOf(nuoviTipi);
    }

    public List<Volontario> nuoviVolontari() {
        return List.copyOf(nuoviVolontari.values());
    }

    public int nuoveAssociazioni() {
        return nuoveAssociazioni.size();
    }

    public boolean vuota() {
        return nuoviLuoghi.isEmpty() && nuoviTipi.isEmpty() && nuoviVolontari.isEmpty() && nuoveAssociazioni.isEmpty();
    }

    /**
     * Ogni nuovo luogo deve avere almeno un tipo di visita, ogni nuovo tipo almeno un volontario
     * e ogni nuovo volontario almeno un tipo di visita.
     */
    public void verificaCompleta() {
        for (Luogo luogo : nuoviLuoghi) {
            if (nuoviTipi.stream().noneMatch(t -> t.luogo() == luogo)) {
                throw new EccezioneDominio("err.luogo.senza_tipi", luogo.nome());
            }
        }
        for (TipoVisita tipo : nuoviTipi) {
            if (volontariDi(tipo).isEmpty()) {
                throw new EccezioneDominio("err.tipo.senza_volontari", tipo.titolo());
            }
        }
        for (Volontario volontario : nuoviVolontari.values()) {
            if (nuoveAssociazioni.stream().noneMatch(a -> a.volontario() == volontario)) {
                throw new EccezioneDominio("err.volontario.senza_tipi", volontario.username());
            }
        }
    }

    void persisti(Connection c, Persistenza p) throws SQLException {
        if (ambitoNuovo) {
            p.ambito().inserisci(c, ambito);
        }
        for (Volontario v : nuoviVolontari.values()) {
            p.utenti().inserisci(c, v);
        }
        for (Luogo l : nuoviLuoghi) {
            p.luoghi().inserisci(c, l);
        }
        for (TipoVisita t : nuoviTipi) {
            p.tipi().inserisci(c, t);
        }
        // anche i tipi nuovi ricevono i volontari qui: sono stati appena inseriti senza associazioni
        for (Associazione a : nuoveAssociazioni) {
            p.tipi().associaVolontario(c, a.tipo(), a.volontario());
        }
    }

    void applica() {
        if (ambitoNuovo) {
            sistema.corpoDati().impostaAmbito(ambito);
        }
        nuoviVolontari.values().forEach(sistema.utenti()::aggiungi);
        nuoviLuoghi.forEach(sistema.corpoDati()::aggiungiLuogo);
        nuoviTipi.forEach(sistema.corpoDati()::aggiungiTipo);
        nuoveAssociazioni.forEach(a -> a.tipo().associaVolontario(a.volontario()));
    }
}
