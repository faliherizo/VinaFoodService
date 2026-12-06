package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Avis de livraison reçu d'un fournisseur (EF-41, ADR 0158), rattaché à la commande envoyée qu'il annonce et au site qui la reçoit. Figé
 * à la réception : un second envoi du même numéro rend le premier (idempotence).
 */
public record AvisLivraison(AvisLivraisonId id, LocataireId locataire, Rattachement rattachement, ContenuAvis contenu, Instant recuLe) {

    /** Fournisseur émetteur, commande (identifiant) et site de livraison. */
    public record Rattachement(FournisseurId fournisseur, UUID commande, UUID site) {

        public Rattachement {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(site, "site");
        }
    }

    public AvisLivraison {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(rattachement, "rattachement");
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(recuLe, "recuLe");
    }
}
