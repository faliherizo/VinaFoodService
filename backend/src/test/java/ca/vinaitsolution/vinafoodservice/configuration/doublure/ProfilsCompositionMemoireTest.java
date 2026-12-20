package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;

import java.util.UUID;

/** Contrat des profils du tableau de bord contre la doublure en mémoire. */
class ProfilsCompositionMemoireTest implements ProfilsCompositionRepositoryContrat {

    private final ProfilsCompositionMemoire memoire = new ProfilsCompositionMemoire();

    @Override
    public ProfilsCompositionRepository profils() {
        return memoire;
    }

    @Override
    public LocataireId nouveauLocataire() {
        return new LocataireId(UUID.randomUUID());
    }
}
