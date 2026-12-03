package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Optional;

/**
 * Licences nommées d'une offre (MT-10 b, règle 2) : quota compris dans l'abonnement et plafond facultatif. Sans plafond, le
 * dépassement du quota est permis et facturé (MT-10 c).
 */
public record QuotaLicences(int incluses, Optional<Integer> plafond) {

    static final String LICENCES_INVALIDES = "locataire.offre.licences-invalides";
    static final String PLAFOND_INVALIDE = "locataire.offre.plafond-invalide";

    public QuotaLicences {
        if (incluses < 0) {
            throw ValidationEchouee.surLeChamp("licencesIncluses", LICENCES_INVALIDES);
        }
        if (plafond.filter(valeur -> valeur < incluses).isPresent()) {
            throw ValidationEchouee.surLeChamp("plafondLicences", PLAFOND_INVALIDE);
        }
    }

    /** Lecture d'une demande : licences incluses obligatoires, plafond absent si non fourni. */
    public static QuotaLicences demande(Integer incluses, Integer plafond) {
        if (incluses == null) {
            throw ValidationEchouee.surLeChamp("licencesIncluses", LICENCES_INVALIDES);
        }
        return new QuotaLicences(incluses, Optional.ofNullable(plafond));
    }

    /** Vrai si ce nombre de licences actives excède le plafond. */
    public boolean estDepassePar(long actives) {
        return plafond.filter(valeur -> actives > valeur).isPresent();
    }
}
