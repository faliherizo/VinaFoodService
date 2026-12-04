package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.doublure.PorteeRecetteContrat;

class PorteeRecetteMemoireTest implements PorteeRecetteContrat {

    @Override
    public PorteeRecette surToutLeTenant() {
        return RecetteDoublures.Portee.complete();
    }

    @Override
    public PorteeRecette sansAucunSite() {
        return RecetteDoublures.Portee.fermee();
    }
}
