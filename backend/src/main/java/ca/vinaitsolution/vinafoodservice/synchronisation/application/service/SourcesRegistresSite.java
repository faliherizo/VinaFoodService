package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireLieuxStockage;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;

import java.util.Objects;

/** Ports publiés lus pour les registres d'un site (VF-40) : lieux de stockage, journée de production, congélation, denrées en stock. */
public record SourcesRegistresSite(RepertoireLieuxStockage lieux, RegistresProductionHorsLigne production,
                                   CongelationsHorsLigne congelations, LotsHorsLigne lots) {

    public SourcesRegistresSite {
        Objects.requireNonNull(lieux, "lieux");
        Objects.requireNonNull(production, "production");
        Objects.requireNonNull(congelations, "congelations");
        Objects.requireNonNull(lots, "lots");
    }
}
