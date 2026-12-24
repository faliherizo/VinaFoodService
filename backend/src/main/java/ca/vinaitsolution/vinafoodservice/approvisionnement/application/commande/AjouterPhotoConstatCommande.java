package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Arrays;
import java.util.Objects;

/** Photo de la non-conformité d'un article de la réception en cours d'une commande (VF-91, EF-39) : octets tels que reçus. */
public final class AjouterPhotoConstatCommande {

    private final Article article;
    private final byte[] octets;
    private final Acteur auteur;

    /** Article photographié : tenant, commande et denrée. */
    public record Article(LocataireId locataire, CommandeId commande, DenreeId denree) {

        public Article {
            Objects.requireNonNull(locataire, "locataire");
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(denree, "denree");
        }
    }

    public AjouterPhotoConstatCommande(Article article, byte[] octets, Acteur auteur) {
        this.article = Objects.requireNonNull(article, "article");
        this.octets = Arrays.copyOf(Objects.requireNonNull(octets, "octets"), octets.length);
        this.auteur = Objects.requireNonNull(auteur, "auteur");
    }

    public LocataireId locataire() {
        return article.locataire();
    }

    public CommandeId commande() {
        return article.commande();
    }

    public DenreeId denree() {
        return article.denree();
    }

    public byte[] octets() {
        return Arrays.copyOf(octets, octets.length);
    }

    public Acteur auteur() {
        return auteur;
    }
}
