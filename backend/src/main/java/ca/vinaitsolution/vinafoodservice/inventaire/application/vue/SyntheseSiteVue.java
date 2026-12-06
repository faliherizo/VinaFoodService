package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Synthèse de l'inventaire d'un site : valeur (EF-31), denrées à surveiller, dernière prise terminée et prise en cours. */
public record SyntheseSiteVue(UUID siteId, StockSiteVue stock, Surveillance surveillance, Optional<DernierePrise> dernierePrise,
                              Optional<PriseVue> priseEnCours) {

    /** Denrées au stock théorique négatif, denrées dont l'écart à la dernière prise dépasse le seuil, et ce seuil. */
    public record Surveillance(long nombreNegatifs, long nombreHorsSeuil, int seuilEcart) {
    }

    /** Dernière prise terminée et la valeur de ses ajustements. */
    public record DernierePrise(UUID id, UUID periodiciteId, Instant termineeLe, BigDecimal ecartValeur) {
    }
}
