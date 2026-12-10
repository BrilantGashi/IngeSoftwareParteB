package it.unibs.ingsw.visite.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Volontario che guida le visite. Conosce le date in cui si è dichiarato disponibile
 * (Information Expert per la disponibilità).
 */
public final class Volontario extends Utente {

    private final NavigableSet<LocalDate> disponibilita = new TreeSet<>();

    public Volontario(long id, String username, String passwordHash, boolean attivo, boolean cambioPasswordRichiesto) {
        super(id, username, passwordHash, attivo, cambioPasswordRichiesto);
    }

    @Override
    public Ruolo ruolo() {
        return Ruolo.VOLONTARIO;
    }

    public boolean disponibileIl(LocalDate data) {
        return disponibilita.contains(data);
    }

    public SortedSet<LocalDate> disponibilitaNelMese(YearMonth mese) {
        return Collections.unmodifiableSortedSet(
                disponibilita.subSet(mese.atDay(1), true, mese.atEndOfMonth(), true));
    }

    /** @post disponibileIl(data) */
    public void aggiungiDisponibilita(LocalDate data) {
        disponibilita.add(Objects.requireNonNull(data, "data"));
        assert disponibileIl(data);
    }

    /** @post !disponibileIl(data) */
    public void rimuoviDisponibilita(LocalDate data) {
        disponibilita.remove(Objects.requireNonNull(data, "data"));
        assert !disponibileIl(data);
    }
}
