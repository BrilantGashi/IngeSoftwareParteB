package it.unibs.ingsw.visite.view.console;

import java.util.List;

/** Scritta "Visite Guidate" in ASCII art (generata con FIGlet, font "small" e "ANSI Shadow"). */
final class Insegna {

    /** Versione compatta, solo caratteri ASCII: va bene su qualunque terminale. */
    static final List<String> COMPATTA = List.of(
            "__   ___    _ _          ___      _    _      _",
            "\\ \\ / (_)__(_) |_ ___   / __|_  _(_)__| |__ _| |_ ___",
            " \\ V /| (_-< |  _/ -_) | (_ | || | / _` / _` |  _/ -_)",
            "  \\_/ |_/__/_|\\__\\___|  \\___|\\_,_|_\\__,_\\__,_|\\__\\___|");

    /** Versione a blocchi Unicode, per terminali larghi almeno {@value #LARGHEZZA_GRANDE} colonne. */
    static final List<String> GRANDE = List.of(
            "██╗   ██╗██╗███████╗██╗████████╗███████╗     ██████╗ ██╗   ██╗██╗██████╗  █████╗ ████████╗███████╗",
            "██║   ██║██║██╔════╝██║╚══██╔══╝██╔════╝    ██╔════╝ ██║   ██║██║██╔══██╗██╔══██╗╚══██╔══╝██╔════╝",
            "██║   ██║██║███████╗██║   ██║   █████╗      ██║  ███╗██║   ██║██║██║  ██║███████║   ██║   █████╗",
            "╚██╗ ██╔╝██║╚════██║██║   ██║   ██╔══╝      ██║   ██║██║   ██║██║██║  ██║██╔══██║   ██║   ██╔══╝",
            " ╚████╔╝ ██║███████║██║   ██║   ███████╗    ╚██████╔╝╚██████╔╝██║██████╔╝██║  ██║   ██║   ███████╗",
            "  ╚═══╝  ╚═╝╚══════╝╚═╝   ╚═╝   ╚══════╝     ╚═════╝  ╚═════╝ ╚═╝╚═════╝ ╚═╝  ╚═╝   ╚═╝   ╚══════╝");

    static final int LARGHEZZA_GRANDE = 98;

    private Insegna() {
    }
}
