package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Fichier exporté d'un rapport : nom proposé, type de média et contenu (VF-24). */
public record ExportVue(String nomFichier, String typeMedia, byte[] contenu) {

    public ExportVue {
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
        return autre instanceof ExportVue export && nomFichier.equals(export.nomFichier) && typeMedia.equals(export.typeMedia)
                && Arrays.equals(contenu, export.contenu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nomFichier, typeMedia, Arrays.hashCode(contenu));
    }

    @Override
    public String toString() {
        return "ExportVue[" + nomFichier + ", " + typeMedia + ", " + contenu.length + " octets]";
    }
}
