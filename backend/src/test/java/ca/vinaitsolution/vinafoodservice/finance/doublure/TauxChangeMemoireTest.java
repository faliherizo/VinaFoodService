package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;

import java.util.UUID;

/** Le contrat du référentiel des taux de change, contre la doublure en mémoire. */
class TauxChangeMemoireTest implements TauxChangeContrat {

    private final TauxChangeMemoire memoire = new TauxChangeMemoire();

    @Override
    public TauxChangeRepository registre() {
        return memoire;
    }

    @Override
    public TauxChangeLecture lecture() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }
}
