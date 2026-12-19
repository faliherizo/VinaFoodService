package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReferencesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireInstallations;

import java.util.Objects;

/** Ports publiés lus pour les données d'un site : sites, réceptions en cours et motifs de retour, prise en cours, registres (VF-40). */
public record SourcesPaquetSite(RepertoireInstallations installations, ReceptionsHorsLigne receptions,
                                ReferencesApprovisionnement references, ComptesHorsLigne comptes,
                                SourcesRegistresSite registres) {

    public SourcesPaquetSite {
        Objects.requireNonNull(installations, "installations");
        Objects.requireNonNull(receptions, "receptions");
        Objects.requireNonNull(references, "references");
        Objects.requireNonNull(comptes, "comptes");
        Objects.requireNonNull(registres, "registres");
    }
}
