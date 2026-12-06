package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;

import java.util.List;
import java.util.Map;

class CibleEssaiTest implements CibleRepriseContrat {

    private final CibleEssai cible = new CibleEssai();
    private final LocataireId locataire = RepriseFabrique.locataire();

    @Override
    public CibleReprise cible() {
        return cible;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public List<LigneRepriseVue> lignesValides() {
        return List.of(new LigneRepriseVue(2, Map.of("code", "A", "nom", "Alpha")), new LigneRepriseVue(3, Map.of("code", "B", "nom", "Beta")));
    }
}
