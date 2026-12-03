package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.identite.application.port.SessionsDemonstration;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerProfilsDemonstrationRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProfilDemonstrationVue;

import java.util.List;

/** Profils de démonstration, dans l'ordre de leur déclaration (liste bornée par la configuration). */
public class ListerProfilsDemonstrationGestionnaire {

    private final SessionsDemonstration sessions;

    public ListerProfilsDemonstrationGestionnaire(SessionsDemonstration sessions) {
        this.sessions = sessions;
    }

    @ReferentielBorne
    public List<ProfilDemonstrationVue> traiter(ListerProfilsDemonstrationRequete requete) {
        return sessions.profils();
    }
}
