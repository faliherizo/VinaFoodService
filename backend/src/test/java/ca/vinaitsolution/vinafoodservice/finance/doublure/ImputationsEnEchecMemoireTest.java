package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationsEnEchecLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ImputationsEnEchecRepository;

import java.util.UUID;

/** Le contrat de la file de reprise, contre la doublure en mémoire. */
class ImputationsEnEchecMemoireTest implements ImputationsEnEchecContrat {

    private final ImputationsEnEchecMemoire memoire = new ImputationsEnEchecMemoire();

    @Override
    public ImputationsEnEchecRepository file() {
        return memoire;
    }

    @Override
    public ImputationsEnEchecLecture lecture() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }
}
