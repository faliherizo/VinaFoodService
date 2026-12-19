package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Binaire d'une pièce jointe à télécharger : nom affiché, type de média reconnu à l'ajout et octets. */
public record FichierPieceJointeVue(String nom, String typeMedia, byte[] contenu) {

    public FichierPieceJointeVue {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(typeMedia, "typeMedia");
        contenu = contenu.clone();
    }

    @Override
    public byte[] contenu() {
        return contenu.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof FichierPieceJointeVue fichier && nom.equals(fichier.nom) && typeMedia.equals(fichier.typeMedia)
                && Arrays.equals(contenu, fichier.contenu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nom, typeMedia, Arrays.hashCode(contenu));
    }

    @Override
    public String toString() {
        return "FichierPieceJointeVue[nom=" + nom + ", typeMedia=" + typeMedia + ", octets=" + contenu.length + "]";
    }
}
