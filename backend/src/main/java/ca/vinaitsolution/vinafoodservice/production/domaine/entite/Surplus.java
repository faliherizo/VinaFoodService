package ca.vinaitsolution.vinafoodservice.production.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SurplusId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Surplus laissé par un repas (EF-45) : un mets, des portions, une date limite d'utilisation et le lieu où il est rangé, rattaché à
 * la production du même repas et du même mets si elle est enregistrée. Écriture en ajout seul : un surplus ne se modifie pas.
 */
public record Surplus(SurplusId id, LocataireId locataire, Mets mets, Quantite portions, Conservation conservation,
                      Optional<ProductionId> production, Saisie saisie) {

    static final String PORTIONS_INVALIDES = "production.surplus.portions-invalides";
    static final String LIMITE_INVALIDE = "production.surplus.limite-invalide";
    /** Une date limite ne s'éloigne pas de plus de 30 jours du repas : au-delà, le surplus se congèle (VF-12). */
    static final int LIMITE_MAXIMALE_JOURS = 30;

    /** Le repas et le mets, avec son nom au moment de l'écriture. */
    public record Mets(Repas repas, RecetteId recette, String nom) {

        public Mets {
            Objects.requireNonNull(repas, "repas");
            Objects.requireNonNull(recette, "recette");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Date limite d'utilisation et lieu de rangement, avec son nom au moment de l'écriture. */
    public record Conservation(LocalDate utiliserAuPlusTard, LieuId lieu, String nomLieu) {

        public Conservation {
            Objects.requireNonNull(utiliserAuPlusTard, "utiliserAuPlusTard");
            Objects.requireNonNull(lieu, "lieu");
            Objects.requireNonNull(nomLieu, "nomLieu");
        }
    }

    public Surplus {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(conservation, "conservation");
        Objects.requireNonNull(production, "production");
        Objects.requireNonNull(saisie, "saisie");
        if (portions.estNulle()) {
            throw ValidationEchouee.surLeChamp("portions", PORTIONS_INVALIDES);
        }
        LocalDate jour = mets.repas().jour();
        LocalDate limite = conservation.utiliserAuPlusTard();
        if (limite.isBefore(jour) || limite.isAfter(jour.plusDays(LIMITE_MAXIMALE_JOURS))) {
            throw ValidationEchouee.surLeChamp("utiliserAuPlusTard", LIMITE_INVALIDE);
        }
    }
}
