package ca.vinaitsolution.vinafoodservice.portabilite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.portabilite.application.commande.ProduireArchiveCommande;
import ca.vinaitsolution.vinafoodservice.portabilite.application.port.ArchiveTenant;

/** Écrit l'archive complète du tenant (MT-09 a, règles 1 à 3) ; appelé seulement après {@link ExporterTenantGestionnaire}. */
public class ProduireArchiveGestionnaire {

    private final ArchiveTenant archive;

    public ProduireArchiveGestionnaire(ArchiveTenant archive) {
        this.archive = archive;
    }

    public void traiter(ProduireArchiveCommande commande) {
        archive.ecrire(commande.locataire(), commande.sortie());
    }
}
