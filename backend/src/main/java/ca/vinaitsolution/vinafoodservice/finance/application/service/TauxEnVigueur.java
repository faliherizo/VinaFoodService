package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;

import java.time.LocalDate;

/**
 * Taux à appliquer à une pièce (ADR 0172) : 1 dans la devise de tenue du tenant, sinon le taux de change en vigueur à la date de la
 * pièce, lu dans le référentiel du tenant.
 */
public record TauxEnVigueur(DeviseTenue tenue, TauxChangeRepository taux) {

    public static final String INTROUVABLE = "finance.taux.introuvable";

    /** @throws ValidationEchouee sur {@code devise} si aucun taux de cette devise n'est en vigueur à ce jour */
    public TauxApplique pour(LocataireId locataire, Devise devise, LocalDate jour) {
        Devise cible = tenue.de(locataire);
        if (devise.equals(cible)) {
            return TauxApplique.identite(devise, jour);
        }
        return TauxChange.enVigueur(taux.candidats(locataire, devise, jour), devise, jour).map(trouve -> trouve.vers(cible))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("devise", INTROUVABLE));
    }
}
