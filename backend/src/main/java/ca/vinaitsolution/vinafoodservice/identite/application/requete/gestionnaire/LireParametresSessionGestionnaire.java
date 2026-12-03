package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireParametresSessionRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ParametresSessionVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;

import java.util.Optional;

/** Délai d'inactivité du tenant, ou celui par défaut s'il n'en a pas défini (ST-25, H-1). */
public class LireParametresSessionGestionnaire {

    private final ParametresSessionRepository parametres;

    public LireParametresSessionGestionnaire(ParametresSessionRepository parametres) {
        this.parametres = parametres;
    }

    /** Toujours présent : un tenant sans réglage a le délai par défaut. */
    public Optional<ParametresSessionVue> traiter(LireParametresSessionRequete requete) {
        ParametresSession courants = parametres.charger(requete.locataire()).orElseGet(() -> ParametresSession.parDefaut(requete.locataire()));
        return Optional.of(new ParametresSessionVue(courants.inactivite().minutes(),
                courants.dureeAbsolue().map(DureeAbsolueSession::minutes).orElse(null)));
    }
}
