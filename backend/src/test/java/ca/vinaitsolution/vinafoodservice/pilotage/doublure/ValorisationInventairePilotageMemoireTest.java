package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;

import java.util.UUID;

class ValorisationInventairePilotageMemoireTest implements ValorisationInventairePilotageContrat {

    private final ValorisationInventairePilotageMemoire memoire = new ValorisationInventairePilotageMemoire();

    @Override
    public ValorisationInventairePilotage valorisation() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void inscrire(LocataireId locataire, Mouvement mouvement) {
        memoire.inscrire(locataire, mouvement);
    }
}
