package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

class AnnuaireAuteursMemoireTest implements AnnuaireAuteursContrat {

    private final AnnuaireAuteursMemoire memoire = new AnnuaireAuteursMemoire();

    @Override
    public AnnuaireAuteurs annuaire() {
        return memoire;
    }

    @Override
    public void inscrire(LocataireId locataire, String sujet, String nomAffiche) {
        memoire.inscrire(locataire, sujet, nomAffiche);
    }
}
