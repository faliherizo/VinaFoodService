package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.recette.application.port.NormeRecette;
import ca.vinaitsolution.vinafoodservice.recette.doublure.NormeRecetteContrat;
import ca.vinaitsolution.vinafoodservice.recette.doublure.NormeRecetteMemoire;

/** La doublure de la norme respecte le contrat du port (LSP). */
class NormeRecetteMemoireTest implements NormeRecetteContrat {

    private final NormeRecetteMemoire norme = new NormeRecetteMemoire();

    @Override
    public NormeRecette norme() {
        return norme;
    }
}
