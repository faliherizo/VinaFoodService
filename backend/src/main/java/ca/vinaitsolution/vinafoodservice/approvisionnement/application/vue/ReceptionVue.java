package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Réception telle que lue : bon de livraison, état, version, commencement et attestation, dernier constat de chaque article, demande
 * de remboursement figée à l'attestation.
 */
public record ReceptionVue(UUID id, Bon bon, Suivi suivi, List<ConstatSaisi> constats, Optional<RemboursementVue> remboursement) {

    /** Numéro du bon de livraison et jour de la livraison. */
    public record Bon(String numero, LocalDate livreLe) {
    }

    /** État, version, commencement et attestation. */
    public record Suivi(EtatReception etat, long version, Acte commencee, Optional<Acte> attestee) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(commencee, "commencee");
            Objects.requireNonNull(attestee, "attestee");
        }
    }

    /** Demande de remboursement : numéro, montant, émission et retours. */
    public record RemboursementVue(String numero, BigDecimal montant, Instant emiseLe, List<RetourFournisseur> retours) {

        public RemboursementVue {
            retours = List.copyOf(retours);
        }
    }

    public ReceptionVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(bon, "bon");
        Objects.requireNonNull(suivi, "suivi");
        constats = List.copyOf(constats);
        Objects.requireNonNull(remboursement, "remboursement");
    }
}
