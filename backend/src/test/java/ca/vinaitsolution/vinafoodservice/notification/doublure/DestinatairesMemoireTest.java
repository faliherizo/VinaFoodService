package ca.vinaitsolution.vinafoodservice.notification.doublure;

import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class DestinatairesMemoireTest implements DestinatairesRepositoryContrat {

    private final DestinatairesMemoire memoire = new DestinatairesMemoire();

    @Override
    public DestinatairesRepository destinataires() {
        return memoire;
    }
}
