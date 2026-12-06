package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

class RolesActeursMemoireTest implements RolesActeursContrat {

    private final RolesActeursMemoire memoire = new RolesActeursMemoire();

    @Override
    public RolesActeurs roles() {
        return memoire;
    }

    @Override
    public void attribuer(LocataireId locataire, String sujet, List<String> roles) {
        memoire.attribuer(locataire, new Acteur(sujet), roles);
    }
}
