package it.unibs.ingsw.visite.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/** Date precluse: giorni in cui non si possono svolgere visite (festività, eventi, chiusure...). */
public final class Calendario {

    private final NavigableSet<LocalDate> datePrecluse = new TreeSet<>();

    public boolean preclusa(LocalDate data) {
        return datePrecluse.contains(data);
    }

    public SortedSet<LocalDate> precluseNelMese(YearMonth mese) {
        return Collections.unmodifiableSortedSet(
                datePrecluse.subSet(mese.atDay(1), true, mese.atEndOfMonth(), true));
    }

    public SortedSet<LocalDate> tutte() {
        return Collections.unmodifiableSortedSet(datePrecluse);
    }

    /** @post preclusa(data) */
    public void aggiungi(LocalDate data) {
        Objects.requireNonNull(data, "data");
        datePrecluse.add(data);
        assert preclusa(data);
    }

    /** @post !preclusa(data) */
    public void rimuovi(LocalDate data) {
        datePrecluse.remove(data);
        assert !preclusa(data);
    }
}
