package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Arrays;
import java.util.Objects;

/**
 * Ce qui a été déposé : type de données, option d'activation (les recettes reprises naissent actives plutôt qu'en brouillon) et
 * octets du fichier, conservés pour qu'un lot se rejoue tel qu'il a été validé. Copié à l'entrée et à la sortie : immuable.
 */
public record ContenuLot(TypeReprise type, boolean activer, byte[] fichier) {

    public ContenuLot {
        Objects.requireNonNull(type, "type");
        fichier = fichier.clone();
    }

    @Override
    public byte[] fichier() {
        return fichier.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof ContenuLot contenu && type.equals(contenu.type) && activer == contenu.activer
                && Arrays.equals(fichier, contenu.fichier);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, activer, Arrays.hashCode(fichier));
    }

    @Override
    public String toString() {
        return "ContenuLot[" + type.code() + ", " + fichier.length + " octets]";
    }
}
