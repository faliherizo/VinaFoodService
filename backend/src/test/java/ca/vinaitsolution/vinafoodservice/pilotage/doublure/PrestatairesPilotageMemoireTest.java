package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;

import java.util.UUID;

class PrestatairesPilotageMemoireTest implements PrestatairesPilotageContrat {

    private final PrestatairesPilotageMemoire memoire = new PrestatairesPilotageMemoire();

    @Override
    public PrestatairesPilotage prestataires() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void affecter(LocataireId locataire, AffectationPilotageVue affectation) {
        memoire.du(locataire).add(affectation);
    }
}
