package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Fichier rendu par la finance (VF-41) : nom proposé, type de média et contenu. */
public record ExportFinanceVue(String nomFichier, String typeMedia, byte[] contenu) {

    public ExportFinanceVue {
        Objects.requireNonNull(nomFichier, "nomFichier");
        Objects.requireNonNull(typeMedia, "typeMedia");
        contenu = contenu.clone();
    }

    @Override
    public byte[] contenu() {
        return contenu.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof ExportFinanceVue export && nomFichier.equals(export.nomFichier) && typeMedia.equals(export.typeMedia)
                && Arrays.equals(contenu, export.contenu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nomFichier, typeMedia, Arrays.hashCode(contenu));
    }

    @Override
    public String toString() {
        return "ExportFinanceVue[" + nomFichier + ", " + typeMedia + ", " + contenu.length + " octets]";
    }
}
