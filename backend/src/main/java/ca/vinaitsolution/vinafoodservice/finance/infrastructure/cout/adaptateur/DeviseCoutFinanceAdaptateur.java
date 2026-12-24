package ca.vinaitsolution.vinafoodservice.finance.infrastructure.cout.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DeviseCout;
import ca.vinaitsolution.vinafoodservice.finance.application.port.DeviseTenuePubliee;
import org.springframework.stereotype.Component;

/**
 * Devise des montants du coût de revient (VF-88) : la finance sert au port du coût sa devise de tenue (VF-52, ADR 0172), le dollar
 * canadien si le tenant ne l'a jamais fixée. La finance dépend déjà du coût ({@code CoutsPublies}) : l'adaptateur loge ici pour
 * n'ouvrir aucun cycle entre modules.
 */
@Component
public class DeviseCoutFinanceAdaptateur implements DeviseCout {

    private final DeviseTenuePubliee devise;

    public DeviseCoutFinanceAdaptateur(DeviseTenuePubliee devise) {
        this.devise = devise;
    }

    @Override
    public String devise(LocataireId locataire) {
        return devise.devise(locataire);
    }
}
