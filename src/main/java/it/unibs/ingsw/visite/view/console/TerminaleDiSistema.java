package it.unibs.ingsw.visite.view.console;

import java.io.BufferedReader;
import java.io.Console;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;

/**
 * Terminale reale: legge da {@link System#console()} quando disponibile (password nascoste),
 * altrimenti dallo standard input; scrive sullo standard output con la codifica indicata.
 */
public final class TerminaleDiSistema implements Terminale {

    private final Console console;
    private final BufferedReader ingresso;
    private final PrintStream uscita;
    private final CharsetEncoder codifica;

    public TerminaleDiSistema(Charset codificaUscita) {
        this.console = AmbienteTerminale.interattivo() ? System.console() : null;
        this.ingresso = console != null ? null
                : new BufferedReader(new InputStreamReader(System.in, AmbienteTerminale.charsetIngresso()));
        this.uscita = new PrintStream(new FileOutputStream(FileDescriptor.out), true, codificaUscita);
        this.codifica = codificaUscita.newEncoder();
    }

    @Override
    public String leggiRiga() {
        uscita.flush();
        String riga;
        if (console != null) {
            riga = console.readLine();
        } else {
            try {
                riga = ingresso.readLine();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        if (riga == null) {
            throw new FineInputException();
        }
        return riga;
    }

    @Override
    public String leggiPassword() {
        if (console == null) {
            return leggiRiga();
        }
        uscita.flush();
        char[] password = console.readPassword();
        if (password == null) {
            throw new FineInputException();
        }
        return new String(password);
    }

    @Override
    public void scrivi(String testo) {
        uscita.print(Testo.traslittera(testo, codifica));
        uscita.flush();
    }
}
