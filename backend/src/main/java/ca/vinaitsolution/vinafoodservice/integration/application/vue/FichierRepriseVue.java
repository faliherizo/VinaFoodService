package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Fichier rendu au téléchargement (gabarit, rapport) : nom, type de média et octets (copiés : immuable). */
public record FichierRepriseVue(String nomFichier, String typeMedia, byte[] contenu) {

    public FichierRepriseVue {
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
        return autre instanceof FichierRepriseVue fichier && nomFichier.equals(fichier.nomFichier)
                && typeMedia.equals(fichier.typeMedia) && Arrays.equals(contenu, fichier.contenu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nomFichier, typeMedia, Arrays.hashCode(contenu));
    }

    @Override
    public String toString() {
        return "FichierRepriseVue[" + nomFichier + ", " + contenu.length + " octets]";
    }
}
