package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

/** Pièce jointe à une demande (VF-41) : nom affiché reçu, octets reçus (bornés par l'API) et auteur. */
public record JoindrePieceCommande(LocataireId locataire, UUID demande, String nom, byte[] octets, Acteur auteur) {

    public JoindrePieceCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demande, "demande");
        octets = octets.clone();
        Objects.requireNonNull(auteur, "auteur");
    }

    @Override
    public byte[] octets() {
        return octets.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof JoindrePieceCommande commande && locataire.equals(commande.locataire) && demande.equals(commande.demande)
                && Objects.equals(nom, commande.nom) && Arrays.equals(octets, commande.octets) && auteur.equals(commande.auteur);
    }

    @Override
    public int hashCode() {
        return Objects.hash(locataire, demande, nom, Arrays.hashCode(octets), auteur);
    }

    @Override
    public String toString() {
        return "JoindrePieceCommande[demande=" + demande + ", octets=" + octets.length + "]";
    }
}
