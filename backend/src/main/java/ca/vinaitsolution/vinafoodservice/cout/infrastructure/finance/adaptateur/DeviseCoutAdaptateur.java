package ca.vinaitsolution.vinafoodservice.cout.infrastructure.finance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.DeviseCout;
import ca.vinaitsolution.vinafoodservice.finance.application.port.DeviseTenuePubliee;
import org.springframework.stereotype.Component;

/** Devise de tenue publiée par la finance (VF-52, ADR 0172) ; le dollar canadien si le tenant ne l'a jamais fixée. */
@Component
public class DeviseCoutAdaptateur implements DeviseCout {

    private final DeviseTenuePubliee devise;

    public DeviseCoutAdaptateur(DeviseTenuePubliee devise) {
        this.devise = devise;
    }

    @Override
    public String devise(LocataireId locataire) {
        return devise.devise(locataire);
    }
}
