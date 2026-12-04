package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Contrat d'approvisionnement tel que listé : fournisseur, numéro, période, sites, nombre de prix convenus, état au jour et version. */
public record ContratVue(UUID id, UUID fournisseurId, String numero, LocalDate debut, LocalDate fin, List<UUID> siteIds, int nombrePrixConvenus, String etat, long version) {

    public ContratVue {
        siteIds = List.copyOf(siteIds);
    }
}
