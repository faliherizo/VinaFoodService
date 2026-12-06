package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Écriture en vigueur du registre des pertes ; la valeur n'est rendue qu'à qui lit les coûts du site. */
public record PerteVue(UUID id, Constat constat, Classement classement, Evaluation evaluation, Optional<Correction> correction,
                       Instant saisieLe) {

    /** Jour, repas facultatif, objet et quantité (sans unité : des portions du mets). */
    public record Constat(UUID siteId, LocalDate jour, Optional<UUID> typeRepasId, Objet objet, BigDecimal quantite,
                          Optional<UUID> uniteId) {
    }

    /** Mets ou denrée perdu, et son nom au moment de l'écriture. */
    public record Objet(String nature, UUID id, String nom) {
    }

    /** Catégorie, cause, lieu et commentaire. */
    public record Classement(UUID categorieId, UUID causeId, Optional<UUID> lieuId, Optional<String> commentaire) {
    }

    /** Valeur au moment de l'écriture, si elle se calcule et si elle est lisible ; dépassement de la production confirmé. */
    public record Evaluation(Optional<BigDecimal> valeur, boolean valeurPartielle, boolean depassementConfirme) {

        /** La même évaluation, sans montant (lecteur sans {@code cout.lire} sur le site). */
        public Evaluation sansMontant() {
            return new Evaluation(Optional.empty(), false, depassementConfirme);
        }
    }

    /** La perte que cette écriture corrige, et pourquoi. */
    public record Correction(UUID perteId, String motif) {
    }

    /** La même écriture, sans montant. */
    public PerteVue sansMontant() {
        return new PerteVue(id, constat, classement, evaluation.sansMontant(), correction, saisieLe);
    }
}
