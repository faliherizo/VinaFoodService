package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AchatsPilotage;

import java.util.UUID;

class AchatsPilotageMemoireTest implements AchatsPilotageContrat {

    private final AchatsPilotageMemoire memoire = new AchatsPilotageMemoire();

    @Override
    public AchatsPilotage achats() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void recevoir(LocataireId locataire, Recu recu) {
        memoire.recevoir(locataire, recu);
    }

    @Override
    public void classer(LocataireId locataire, UUID denree, UUID famille) {
        memoire.classer(locataire, denree, famille);
    }
}
