package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.DecisionRecommandationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.UUID;

/** La doublure des décisions respecte le contrat de l'adaptateur PostgreSQL. */
class DecisionsRecommandationMemoireTest implements DecisionsRecommandationContrat {

    private final DecisionsRecommandationMemoire memoire = new DecisionsRecommandationMemoire();

    @Override
    public DecisionRecommandationRepository decisions() {
        return memoire;
    }

    @Override
    public DecisionsRecommandationLecture lecture() {
        return memoire;
    }

    @Override
    public CycleId cycle(LocataireId locataire) {
        return new CycleId(UUID.randomUUID());
    }
}
