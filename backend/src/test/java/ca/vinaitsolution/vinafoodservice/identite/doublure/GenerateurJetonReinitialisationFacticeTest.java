package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;

class GenerateurJetonReinitialisationFacticeTest implements GenerateurJetonReinitialisationContrat {

    private final GenerateurJetonReinitialisationFactice generateur = new GenerateurJetonReinitialisationFactice();

    @Override
    public GenerateurJetonReinitialisation generateur() {
        return generateur;
    }
}
