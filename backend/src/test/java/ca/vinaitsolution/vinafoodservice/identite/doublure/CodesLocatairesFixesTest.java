package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.UUID;

class CodesLocatairesFixesTest implements CodesLocatairesContrat {

    private final CodesLocatairesFixes codes = new CodesLocatairesFixes();

    @Override
    public CodesLocataires codes() {
        return codes;
    }

    @Override
    public LocataireId inscrire(String code, boolean estActif) {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        codes.inscrire(code, locataire, estActif);
        return locataire;
    }
}
