package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * Ajout d'une photographie à une recette (EF-07) : texte de remplacement et octets tels que reçus (au plus 5 Mio + 1 octet lus).
 * Le journal de configuration n'en garde que la taille.
 */
public record AjouterPhotoCommande(LocataireId locataire, RecetteId recette, Optional<String> texteRemplacement, byte[] octets,
                                   Acteur auteur) {

    public AjouterPhotoCommande {
        octets = Objects.requireNonNull(octets, "octets").clone();
    }

    @Override
    public byte[] octets() {
        return octets.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof AjouterPhotoCommande commande && locataire.equals(commande.locataire) && recette.equals(commande.recette)
                && texteRemplacement.equals(commande.texteRemplacement) && Arrays.equals(octets, commande.octets)
                && auteur.equals(commande.auteur);
    }

    @Override
    public int hashCode() {
        return Objects.hash(locataire, recette, texteRemplacement, Arrays.hashCode(octets), auteur);
    }

    @Override
    public String toString() {
        return "AjouterPhotoCommande[" + recette + ", " + octets.length + " octets]";
    }
}
