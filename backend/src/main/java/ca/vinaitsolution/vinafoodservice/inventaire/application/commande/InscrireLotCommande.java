package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Inscription en lot d'une partie du stock présent hors lot (EF-34) : sa péremption (exigée), le numéro du fournisseur et le lieu où il
 * est rangé. Aucun mouvement du journal : la position ne change pas, elle se répartit.
 */
public record InscrireLotCommande(LocataireId locataire, SiteId site, Saisie saisie, Acteur auteur) {

    /** Denrée, quantité dans l'unité choisie, péremption, numéro du fournisseur, lieu de stockage. */
    public record Saisie(Optional<DenreeId> denree, QuantiteSaisie quantite, Optional<LocalDate> peremption, Optional<String> numero,
                         Optional<LieuId> lieu) {
    }
}
