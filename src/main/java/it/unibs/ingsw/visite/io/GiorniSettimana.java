package it.unibs.ingsw.visite.io;

import it.unibs.ingsw.visite.model.EccezioneDominio;

import java.text.Normalizer;
import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Riconosce i giorni della settimana scritti in italiano o in inglese, per esteso o abbreviati,
 * con o senza accenti: "lunedì mercoledi", "sab, dom", "Monday Friday", "tutti".
 */
public final class GiorniSettimana {

    private static final Map<String, DayOfWeek> NOMI = Map.ofEntries(
            Map.entry("lunedi", DayOfWeek.MONDAY), Map.entry("lun", DayOfWeek.MONDAY),
            Map.entry("monday", DayOfWeek.MONDAY), Map.entry("mon", DayOfWeek.MONDAY),
            Map.entry("martedi", DayOfWeek.TUESDAY), Map.entry("mar", DayOfWeek.TUESDAY),
            Map.entry("tuesday", DayOfWeek.TUESDAY), Map.entry("tue", DayOfWeek.TUESDAY),
            Map.entry("mercoledi", DayOfWeek.WEDNESDAY), Map.entry("mer", DayOfWeek.WEDNESDAY),
            Map.entry("wednesday", DayOfWeek.WEDNESDAY), Map.entry("wed", DayOfWeek.WEDNESDAY),
            Map.entry("giovedi", DayOfWeek.THURSDAY), Map.entry("gio", DayOfWeek.THURSDAY),
            Map.entry("thursday", DayOfWeek.THURSDAY), Map.entry("thu", DayOfWeek.THURSDAY),
            Map.entry("venerdi", DayOfWeek.FRIDAY), Map.entry("ven", DayOfWeek.FRIDAY),
            Map.entry("friday", DayOfWeek.FRIDAY), Map.entry("fri", DayOfWeek.FRIDAY),
            Map.entry("sabato", DayOfWeek.SATURDAY), Map.entry("sab", DayOfWeek.SATURDAY),
            Map.entry("saturday", DayOfWeek.SATURDAY), Map.entry("sat", DayOfWeek.SATURDAY),
            Map.entry("domenica", DayOfWeek.SUNDAY), Map.entry("dom", DayOfWeek.SUNDAY),
            Map.entry("sunday", DayOfWeek.SUNDAY), Map.entry("sun", DayOfWeek.SUNDAY));

    private GiorniSettimana() {
    }

    /** @throws EccezioneDominio se un nome non è riconosciuto o se non è indicato alcun giorno */
    public static Set<DayOfWeek> analizza(String testo) {
        String normalizzato = Normalizer.normalize(testo == null ? "" : testo, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .strip();
        if (normalizzato.equals("tutti") || normalizzato.equals("all")) {
            return EnumSet.allOf(DayOfWeek.class);
        }
        Set<DayOfWeek> giorni = EnumSet.noneOf(DayOfWeek.class);
        for (String parola : normalizzato.split("[\\s,;]+")) {
            if (parola.isEmpty()) {
                continue;
            }
            DayOfWeek giorno = NOMI.get(parola);
            if (giorno == null) {
                throw new EccezioneDominio("err.import.giorno_sconosciuto", parola);
            }
            giorni.add(giorno);
        }
        if (giorni.isEmpty()) {
            throw new EccezioneDominio("err.tipo.giorni_vuoti");
        }
        return giorni;
    }
}
