package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Fichier d'export du journal : nom (période seulement), format et contenu. */
public record FichierJournalVue(String nom, String format, byte[] contenu) {

    public FichierJournalVue {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(format, "format");
        contenu = contenu.clone();
    }

    @Override
    public byte[] contenu() {
        return contenu.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof FichierJournalVue fichier && nom.equals(fichier.nom) && format.equals(fichier.format)
                && Arrays.equals(contenu, fichier.contenu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nom, format, Arrays.hashCode(contenu));
    }

    @Override
    public String toString() {
        return "FichierJournalVue[" + nom + ", " + format + ", " + contenu.length + " octets]";
    }
}
