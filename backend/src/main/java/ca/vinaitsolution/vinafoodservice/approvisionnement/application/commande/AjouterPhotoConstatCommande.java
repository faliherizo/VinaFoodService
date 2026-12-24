package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Arrays;
import java.util.Objects;

/** Photo de la non-conformité d'un article de la réception en cours d'une commande (VF-91, EF-39) : octets tels que reçus. */
public final class AjouterPhotoConstatCommande {

    private final LocataireId locataire;
    private final CommandeId commande;
    private final DenreeId denree;
    private final byte[] octets;
    private final Acteur auteur;

    public AjouterPhotoConstatCommande(LocataireId locataire, CommandeId commande, DenreeId denree, byte[] octets, Acteur auteur) {
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.commande = Objects.requireNonNull(commande, "commande");
        this.denree = Objects.requireNonNull(denree, "denree");
        this.octets = Arrays.copyOf(Objects.requireNonNull(octets, "octets"), octets.length);
        this.auteur = Objects.requireNonNull(auteur, "auteur");
    }

    public LocataireId locataire() {
        return locataire;
    }

    public CommandeId commande() {
        return commande;
    }

    public DenreeId denree() {
        return denree;
    }

    public byte[] octets() {
        return Arrays.copyOf(octets, octets.length);
    }

    public Acteur auteur() {
        return auteur;
    }
}
