package it.unibs.ingsw.visite.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Corpo dati del sistema: ambito territoriale, luoghi e tipi di visita (con i volontari associati).
 * È l'Information Expert per le regole che coinvolgono più elementi: unicità di nomi e titoli,
 * conflitti di orario nello stesso luogo, effetti a cascata delle rimozioni.
 */
public final class CorpoDati {

    private AmbitoTerritoriale ambito;
    private final List<Luogo> luoghi = new ArrayList<>();
    private final List<TipoVisita> tipi = new ArrayList<>();

    // ------------------------------------------------------------------ ambito

    public Optional<AmbitoTerritoriale> ambito() {
        return Optional.ofNullable(ambito);
    }

    public boolean ambitoDefinito() {
        return ambito != null;
    }

    /** @pre !ambitoDefinito() */
    public void impostaAmbito(AmbitoTerritoriale nuovo) {
        if (ambito != null) {
            throw new IllegalStateException("ambito territoriale già definito");
        }
        ambito = Objects.requireNonNull(nuovo, "ambito");
    }

    // ------------------------------------------------------------------ interrogazioni

    public List<Luogo> luoghi() {
        return luoghi.stream().sorted(Comparator.comparing(Luogo::nome, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    public List<Luogo> luoghiAttivi() {
        return luoghi().stream().filter(Luogo::attivo).toList();
    }

    public List<TipoVisita> tipi() {
        return tipi.stream().sorted(Comparator.comparing(TipoVisita::titolo, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    public List<TipoVisita> tipiAttivi() {
        return tipi().stream().filter(TipoVisita::attivo).toList();
    }

    public List<TipoVisita> tipiAttiviDi(Luogo luogo) {
        return tipiAttivi().stream().filter(t -> t.luogo() == luogo).toList();
    }

    public List<TipoVisita> tipiDi(Volontario volontario) {
        return tipi().stream().filter(t -> t.haVolontario(volontario)).toList();
    }

    public List<TipoVisita> tipiAttiviDi(Volontario volontario) {
        return tipiAttivi().stream().filter(t -> t.haVolontario(volontario)).toList();
    }

    public Optional<Luogo> luogoAttivo(String nome) {
        return luoghiAttivi().stream().filter(l -> Validazione.stessoNome(l.nome(), nome)).findFirst();
    }

    public Optional<TipoVisita> tipoAttivo(String titolo) {
        return tipiAttivi().stream().filter(t -> Validazione.stessoNome(t.titolo(), titolo)).findFirst();
    }

    // ------------------------------------------------------------------ verifiche e aggiunte

    /**
     * Verifica che un nuovo luogo possa essere aggiunto: il nome deve essere unico tra i luoghi attivi.
     * (L'appartenenza del comune all'ambito è garantita da chi crea l'indirizzo, che sceglie il comune dall'ambito.)
     *
     * @param altriNuovi luoghi in corso di inserimento nella stessa operazione
     */
    public void verificaNuovoLuogo(Luogo luogo, Collection<Luogo> altriNuovi) {
        boolean duplicato = luogoAttivo(luogo.nome()).isPresent()
                || altriNuovi.stream().anyMatch(l -> l != luogo && Validazione.stessoNome(l.nome(), luogo.nome()));
        if (duplicato) {
            throw new EccezioneDominio("err.luogo.nome_duplicato", luogo.nome());
        }
    }

    /**
     * Verifica che un nuovo tipo di visita possa essere aggiunto: titolo unico tra i tipi attivi
     * e nessun conflitto di orario con gli altri tipi dello stesso luogo.
     *
     * @param altriNuovi tipi in corso di inserimento nella stessa operazione
     */
    public void verificaNuovoTipo(TipoVisita tipo, Collection<TipoVisita> altriNuovi) {
        List<TipoVisita> confronto = new ArrayList<>(tipiAttivi());
        altriNuovi.stream().filter(t -> t != tipo).forEach(confronto::add);
        for (TipoVisita altro : confronto) {
            if (Validazione.stessoNome(altro.titolo(), tipo.titolo())) {
                throw new EccezioneDominio("err.tipo.titolo_duplicato", tipo.titolo());
            }
            if (tipo.entraInConflittoCon(altro)) {
                throw new EccezioneDominio("err.tipo.conflitto_orario", tipo.titolo(), altro.titolo(), tipo.luogo().nome());
            }
        }
    }

    /** Registra un luogo già verificato e salvato. */
    public void aggiungiLuogo(Luogo luogo) {
        assert luogo.persistita() && !luoghi.contains(luogo);
        luoghi.add(luogo);
    }

    /** Registra un tipo di visita già verificato e salvato. */
    public void aggiungiTipo(TipoVisita tipo) {
        assert tipo.persistita() && !tipi.contains(tipo);
        tipi.add(tipo);
    }

    // ------------------------------------------------------------------ rimozioni

    public EffettiRimozione effettiRimozione(Luogo luogo, List<Volontario> volontariAttivi) {
        return calcolaEffetti(Set.of(luogo), Set.of(), Set.of(), volontariAttivi);
    }

    public EffettiRimozione effettiRimozione(TipoVisita tipo, List<Volontario> volontariAttivi) {
        return calcolaEffetti(Set.of(), Set.of(tipo), Set.of(), volontariAttivi);
    }

    public EffettiRimozione effettiRimozione(Volontario volontario, List<Volontario> volontariAttivi) {
        return calcolaEffetti(Set.of(), Set.of(), Set.of(volontario), volontariAttivi);
    }

    /**
     * Propaga una rimozione fino al punto fisso:
     * luogo rimosso ⇒ i suoi tipi; tipo senza volontari attivi ⇒ rimosso;
     * luogo senza tipi attivi ⇒ rimosso; volontario senza tipi attivi ⇒ rimosso.
     * Non modifica nulla: restituisce solo cosa andrebbe disattivato.
     */
    private EffettiRimozione calcolaEffetti(Set<Luogo> luoghiIniziali, Set<TipoVisita> tipiIniziali,
                                            Set<Volontario> volontariIniziali, List<Volontario> volontariAttivi) {
        Set<Luogo> l = new LinkedHashSet<>(luoghiIniziali);
        Set<TipoVisita> t = new LinkedHashSet<>(tipiIniziali);
        Set<Volontario> v = new LinkedHashSet<>(volontariIniziali);
        boolean cambiato = true;
        while (cambiato) {
            cambiato = false;
            for (TipoVisita tipo : tipiAttivi()) {
                if (t.contains(tipo)) {
                    continue;
                }
                boolean luogoRimosso = l.contains(tipo.luogo());
                boolean senzaVolontari = tipo.volontariAttivi().stream().allMatch(v::contains);
                if (luogoRimosso || senzaVolontari) {
                    cambiato |= t.add(tipo);
                }
            }
            for (Luogo luogo : luoghiAttivi()) {
                if (!l.contains(luogo) && t.containsAll(tipiAttiviDi(luogo))) {
                    cambiato |= l.add(luogo);
                }
            }
            for (Volontario volontario : volontariAttivi) {
                if (!v.contains(volontario) && t.containsAll(tipiAttiviDi(volontario))) {
                    cambiato |= v.add(volontario);
                }
            }
        }
        return new EffettiRimozione(l, t, v);
    }
}
