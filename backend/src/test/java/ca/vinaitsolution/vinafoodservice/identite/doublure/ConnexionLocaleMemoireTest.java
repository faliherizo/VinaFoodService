package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

class ConnexionLocaleMemoireTest implements ConnexionLocaleContrat {

    private final ConnexionLocaleMemoire memoire = new ConnexionLocaleMemoire();
    private final IdentiteMemoire identite = new IdentiteMemoire();

    @Override
    public ParametresConnexionLocaleRepository parametres() {
        return memoire;
    }

    @Override
    public CompteLocalRepository comptes() {
        return memoire;
    }

    @Override
    public LienReinitialisationRepository liens() {
        return memoire;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return identite;
    }
}
