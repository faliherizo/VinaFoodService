package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;

/** Le contrat des compléments d'aide exécuté contre la doublure en mémoire. */
class ComplementAideMemoireTest implements ComplementAideRepositoryContrat {

    private final ComplementAideMemoire memoire = new ComplementAideMemoire();

    @Override
    public ComplementAideRepository complements() {
        return memoire;
    }
}
