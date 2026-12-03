package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.OuvrirSessionDemonstrationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.SessionsDemonstration;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.SessionDemonstrationVue;

/** Ouvre la session d'un profil de démonstration déclaré ; un code inconnu répond comme une ressource absente. */
public class OuvrirSessionDemonstrationGestionnaire {

    public static final String PROFIL_INCONNU = "identite.demonstration.profil-inconnu";

    private final SessionsDemonstration sessions;

    public OuvrirSessionDemonstrationGestionnaire(SessionsDemonstration sessions) {
        this.sessions = sessions;
    }

    public SessionDemonstrationVue traiter(OuvrirSessionDemonstrationCommande commande) {
        String profil = commande.profil() == null ? "" : commande.profil();
        return sessions.ouvrir(profil).orElseThrow(() -> new RessourceIntrouvable(PROFIL_INCONNU));
    }
}
