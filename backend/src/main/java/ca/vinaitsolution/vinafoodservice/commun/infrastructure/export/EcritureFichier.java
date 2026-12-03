package ca.vinaitsolution.vinafoodservice.commun.infrastructure.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;

/** Octets d'un fichier écrit dans un flux en mémoire ; une erreur d'entrée-sortie devient une erreur non vérifiée. */
public final class EcritureFichier {

    /** Ce qui écrit le fichier dans le flux reçu. */
    @FunctionalInterface
    public interface Ecriture {

        void ecrire(OutputStream sortie) throws IOException;
    }

    private EcritureFichier() {
    }

    public static byte[] octets(Ecriture ecriture) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try {
            ecriture.ecrire(sortie);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
        return sortie.toByteArray();
    }
}
