package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Écriture du journal : site, date d'effet, nature, montant signé, devise, fait d'origine et sa référence, inscription. */
public record EcritureVue(UUID id, Lieu lieu, LocalDate date, Montant montant, Origine origine, Instant inscriteLe) {

    /** Site et son nom (résolu par l'organisation). */
    public record Lieu(UUID siteId, String siteNom) {
    }

    /** Nature, montant signé et devise. */
    public record Montant(String nature, BigDecimal valeur, String devise) {
    }

    /** Source et référence lisible du fait. */
    public record Origine(String source, String reference) {
    }

    public EcritureVue avecSiteNom(String nom) {
        return new EcritureVue(id, new Lieu(lieu.siteId(), nom), date, montant, origine, inscriteLe);
    }
}
