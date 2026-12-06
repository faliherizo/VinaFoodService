package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Inscription au registre de congélation (EF-44) : un surplus de production (en portions), ou une denrée — un de ses lots, ou son
 * stock hors lot —, sa durée de conservation et son emplacement. La date limite d'utilisation est calculée, jamais saisie.
 */
public record CongelerCommande(LocataireId locataire, SiteId site, Produit produit, Rangement rangement, Acteur auteur) {

    /** Surplus, ou denrée et lot facultatif ; quantité (portions pour un surplus). */
    public record Produit(Optional<SurplusId> surplus, Optional<DenreeId> denree, Optional<LotId> lot, QuantiteSaisie quantite) {
    }

    /** Jour de congélation (aujourd'hui sans valeur), durée de conservation, lieu de stockage et précision de l'emplacement. */
    public record Rangement(Optional<LocalDate> congeleLe, Optional<DureeId> duree, Optional<LieuId> lieu, Optional<String> precision) {
    }
}
