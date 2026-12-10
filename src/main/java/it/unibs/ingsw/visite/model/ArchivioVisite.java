package it.unibs.ingsw.visite.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Tutte le visite generate dai piani mensili, con le relative iscrizioni (archivio storico compreso). */
public final class ArchivioVisite {

    /** Ordine naturale di presentazione: per data, poi per ora di inizio, poi per titolo. */
    public static final Comparator<Visita> CRONOLOGICO = Comparator.comparing(Visita::data)
            .thenComparing(v -> v.tipo().oraInizio())
            .thenComparing(v -> v.tipo().titolo(), String.CASE_INSENSITIVE_ORDER);

    private final List<Visita> visite = new ArrayList<>();

    public List<Visita> tutte() {
        return visite.stream().sorted(CRONOLOGICO).toList();
    }

    public List<Visita> nelMese(YearMonth mese) {
        return tutte().stream().filter(v -> YearMonth.from(v.data()).equals(mese)).toList();
    }

    public List<Visita> nelGiorno(LocalDate data) {
        return tutte().stream().filter(v -> v.data().equals(data)).toList();
    }

    public List<Visita> conStato(StatoVisita stato) {
        return tutte().stream().filter(v -> v.stato() == stato).toList();
    }

    public List<Visita> guidateDa(Volontario volontario) {
        return tutte().stream().filter(v -> v.guida() == volontario).toList();
    }

    public Optional<Visita> visita(TipoVisita tipo, LocalDate data) {
        return visite.stream().filter(v -> v.tipo() == tipo && v.data().equals(data)).findFirst();
    }

    public List<Iscrizione> iscrizioniDi(Fruitore fruitore) {
        return tutte().stream()
                .flatMap(v -> v.iscrizioni().stream())
                .filter(i -> i.fruitore() == fruitore)
                .toList();
    }

    public Optional<Iscrizione> iscrizione(String codice) {
        return visite.stream()
                .flatMap(v -> v.iscrizioni().stream())
                .filter(i -> i.codice().equalsIgnoreCase(codice))
                .findFirst();
    }

    public boolean codiceInUso(String codice) {
        return iscrizione(codice).isPresent();
    }

    /** Registra visite già salvate. */
    public void aggiungiTutte(Collection<Visita> nuove) {
        assert nuove.stream().allMatch(v -> v.persistita() && !visite.contains(v));
        visite.addAll(nuove);
    }

    public int dimensione() {
        return visite.size();
    }
}
