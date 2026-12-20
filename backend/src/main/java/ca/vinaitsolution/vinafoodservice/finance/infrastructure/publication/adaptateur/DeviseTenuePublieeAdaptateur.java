package ca.vinaitsolution.vinafoodservice.finance.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.DeviseTenuePubliee;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Devise de tenue publiée, lue comme la finance la lit elle-même (paramètres du tenant). */
@Component
public class DeviseTenuePublieeAdaptateur implements DeviseTenuePubliee {

    private final DeviseTenue tenue;

    public DeviseTenuePublieeAdaptateur(DeviseTenue tenue) {
        this.tenue = tenue;
    }

    @Override
    @Transactional(readOnly = true)
    public String devise(LocataireId locataire) {
        return tenue.de(locataire).code();
    }
}
