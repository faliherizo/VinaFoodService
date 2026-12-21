package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.List;
import java.util.Objects;

/**
 * Ce que l'expédition fige pour une ligne (VF-23, VF-58 ; ADR 0134, ADR 0185) : sa valorisation et, pour des denrées, les lots
 * réellement sortis de l'inventaire de l'émetteur (aucun pour des mets ou une denrée hors lot).
 */
public record SortieLigne(Valorisation valorisation, List<LotTransfere> lots) {

    public SortieLigne {
        Objects.requireNonNull(valorisation, "valorisation");
        lots = List.copyOf(lots);
    }
}
