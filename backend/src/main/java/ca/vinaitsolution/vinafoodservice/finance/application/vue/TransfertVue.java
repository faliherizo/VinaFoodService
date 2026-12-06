package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Transfert tel que listé (maquette 19) : numéro, nature, sites, état, valeur envoyée, charge interne inscrite, contenu résumé
 * (première ligne et nombre de lignes).
 */
public record TransfertVue(UUID id, String numero, Description description, Montants montants, Instant envoyeLe) {

    /** Nature, sites, type de charge, état et contenu résumé. */
    public record Description(String nature, UUID siteEmetteurId, UUID siteBeneficiaireId, UUID typeChargeId, String etat,
                              ResumeContenu contenu) {

        public Description {
            Objects.requireNonNull(contenu, "contenu");
        }
    }

    /** Première ligne (nom, quantité, unité éventuelle) et nombre de lignes. */
    public record ResumeContenu(String premierObjet, BigDecimal premiereQuantite, Optional<UUID> premiereUniteId, int nombreLignes) {
    }

    /** Valeur envoyée et montant de la charge interne, une fois reçue. */
    public record Montants(BigDecimal valeur, Optional<BigDecimal> chargeInterne) {
    }
}
