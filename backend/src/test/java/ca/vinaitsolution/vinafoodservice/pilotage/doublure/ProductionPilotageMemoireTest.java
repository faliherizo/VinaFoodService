package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;

import java.util.Set;
import java.util.UUID;

class ProductionPilotageMemoireTest implements ProductionPilotageContrat {

    private final ProductionPilotageMemoire memoire = new ProductionPilotageMemoire();

    @Override
    public ProductionPilotage production() {
        return memoire;
    }

    @Override
    public LocataireId tenant(Set<UUID> sites) {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void servir(LocataireId locataire, Servi servi) {
        memoire.servir(locataire, servi);
    }

    @Override
    public void perdre(LocataireId locataire, Perdu perdu) {
        memoire.perdre(locataire, perdu);
    }
}
