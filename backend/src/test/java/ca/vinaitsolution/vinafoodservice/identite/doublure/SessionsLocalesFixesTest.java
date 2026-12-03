package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

class SessionsLocalesFixesTest implements SessionsLocalesContrat {

    private final SessionsLocalesFixes sessions = new SessionsLocalesFixes();

    @Override
    public SessionsLocales sessions() {
        return sessions;
    }

    @Override
    public void preparer(LocataireId locataire, Compte compte) {
        sessions.preparer(locataire, compte);
    }
}
