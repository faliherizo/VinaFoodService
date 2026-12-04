package ca.vinaitsolution.vinafoodservice.organisation.domaine.service;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.FermetureRefusee;

import java.time.LocalDate;
import java.util.List;

/**
 * Effet de la fermeture d'un site sur ses affectations (VF-01d) : aucun prestataire ne dessert un site fermé. Les affectations
 * ouvertes se terminent le jour de la fermeture ; celles qui la dépassent déjà (début ou fin fixée après elle) la refusent,
 * puisqu'une fin ne se fixe qu'une fois.
 */
public final class FermetureSite {

    private FermetureSite() {
    }

    /**
     * Affectations du site à terminer le jour de la fermeture ; les affectations terminées avant ou ce jour-là restent telles
     * quelles.
     *
     * @throws FermetureRefusee si une affectation commence à la date de fermeture ou après, ou se termine après elle
     */
    public static List<AffectationSite> affectationsATerminer(LocalDate fermeture, List<AffectationSite> duSite) {
        if (duSite.stream().anyMatch(affectation -> depasse(affectation, fermeture))) {
            throw new FermetureRefusee();
        }
        return duSite.stream().filter(affectation -> affectation.periode().estOuverte())
                .map(affectation -> affectation.terminer(fermeture)).toList();
    }

    private static boolean depasse(AffectationSite affectation, LocalDate fermeture) {
        return !affectation.periode().debut().isBefore(fermeture)
                || affectation.periode().fin().filter(fin -> fin.isAfter(fermeture)).isPresent();
    }
}
