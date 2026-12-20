package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.finance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.DeviseTenuePubliee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DevisePilotage;
import org.springframework.stereotype.Component;

/** Devise de tenue publiée par la finance (VF-52). */
@Component
public class DevisePilotageAdaptateur implements DevisePilotage {

    private final DeviseTenuePubliee devise;

    public DevisePilotageAdaptateur(DeviseTenuePubliee devise) {
        this.devise = devise;
    }

    @Override
    public String devise(LocataireId locataire) {
        return devise.devise(locataire);
    }
}
