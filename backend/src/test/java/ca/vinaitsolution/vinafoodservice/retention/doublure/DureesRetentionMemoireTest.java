package ca.vinaitsolution.vinafoodservice.retention.doublure;

import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class DureesRetentionMemoireTest implements DureesRetentionRepositoryContrat {

    private final DureesRetentionMemoire memoire = new DureesRetentionMemoire();

    @Override
    public DureesRetentionRepository politiques() {
        return memoire;
    }
}
