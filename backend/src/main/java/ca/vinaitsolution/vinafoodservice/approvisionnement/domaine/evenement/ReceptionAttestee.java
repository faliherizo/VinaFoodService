package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Le chef a attesté la réception d'une commande (EF-40, EF-42 ; ADR 0130) : ce qui est gardé entre en inventaire. Publié dans la
 * transaction de l'attestation ; un abonné du module inventaire écrit une entrée par denrée, idempotente sur la réception. Types neutres
 * (JDK et commun) : aucun type du module ne traverse la frontière. La finance (VF-22) l'impute à la commande reçue, hors de cette
 * transaction. Chaque réception d'une commande livrée en plusieurs fois (VF-91) publie le sien, sous son propre identifiant.
 */
public record ReceptionAttestee(LocataireId locataire, Origine origine, Attestation attestation, List<Entree> entrees)
        implements EvenementDomaine {

    /** Réception attestée, commande qu'elle reçoit et site livré. */
    public record Origine(UUID reception, UUID commande, UUID site) {

        public Origine {
            Objects.requireNonNull(reception, "reception");
            Objects.requireNonNull(commande, "commande");
            Objects.requireNonNull(site, "site");
        }
    }

    /** Qui a attesté, et quand. */
    public record Attestation(Acteur par, Instant le) {

        public Attestation {
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(le, "le");
        }
    }

    /**
     * Denrée gardée : quantité positive dans son unité principale, coût par unité principale (prix figé de la commande ou de la
     * substitution), date de péremption et numéro de lot du fournisseur reçus, qui identifient le lot créé à l'entrée (VF-12, VF-55),
     * et lieu de stockage où ce lot est rangé (VF-91). Un produit d'une autre denrée accepté à la place entre sous sa propre denrée.
     */
    public record Entree(UUID denree, BigDecimal quantite, UUID unite, BigDecimal coutUnitaire, Optional<LocalDate> peremption,
                         Optional<String> numeroLot, Optional<UUID> lieu) {

        public Entree {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(unite, "unite");
            Objects.requireNonNull(coutUnitaire, "coutUnitaire");
            Objects.requireNonNull(peremption, "peremption");
            Objects.requireNonNull(numeroLot, "numeroLot");
            Objects.requireNonNull(lieu, "lieu");
        }

        /** Entrée sans lieu de stockage (VF-10, VF-55). */
        public Entree(UUID denree, BigDecimal quantite, UUID unite, BigDecimal coutUnitaire, Optional<LocalDate> peremption,
                      Optional<String> numeroLot) {
            this(denree, quantite, unite, coutUnitaire, peremption, numeroLot, Optional.empty());
        }
    }

    public ReceptionAttestee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(attestation, "attestation");
        entrees = List.copyOf(entrees);
    }

    public UUID reception() {
        return origine.reception();
    }

    public UUID site() {
        return origine.site();
    }
}
