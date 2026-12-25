package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;

import java.util.Map;
import java.util.UUID;

class ClassementsPertesPilotageMemoireTest implements ClassementsPertesPilotageContrat {

    private final ClassementsPertesPilotageMemoire memoire = new ClassementsPertesPilotageMemoire();

    @Override
    public ClassementsPertesPilotage classements() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }

    @Override
    public void designer(LocataireId locataire, String role, Map<UUID, Map<String, String>> valeurs) {
        memoire.designer(locataire, role, valeurs);
    }
}
