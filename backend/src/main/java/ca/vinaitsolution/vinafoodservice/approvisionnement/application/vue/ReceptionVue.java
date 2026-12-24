package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConstatSaisi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Reliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RetourFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SoldeReliquat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Réception telle que lue : bon de livraison, état, version, commencement et attestation, dernier constat de chaque article, demande
 * de remboursement figée à l'attestation ; livraison (rang, reliquat, quantités attendues d'une réception suivante, livraisons
 * précédentes) et photos de non-conformité (VF-91).
 */
public record ReceptionVue(UUID id, Bon bon, Suivi suivi, List<ConstatSaisi> constats, Optional<RemboursementVue> remboursement,
                           Livraison livraison, List<PhotoConstatVue> photos) {

    /**
     * Rang de la réception (1 pour la première), reliquat et son solde, quantités attendues par denrée (vide pour la première : elle
     * attend les lignes commandées) et réceptions précédentes de la commande, de la première à la dernière.
     */
    public record Livraison(int rang, Reliquat reliquat, Optional<SoldeReliquat> solde, Optional<Map<DenreeId, BigDecimal>> attendues,
                            List<Precedente> precedentes) {

        public static final Livraison PREMIERE = new Livraison(1, Reliquat.AUCUN, Optional.empty(), Optional.empty(), List.of());

        public Livraison {
            Objects.requireNonNull(reliquat, "reliquat");
            Objects.requireNonNull(solde, "solde");
            attendues = Objects.requireNonNull(attendues, "attendues").map(Map::copyOf);
            precedentes = List.copyOf(precedentes);
        }
    }

    /** Réception précédente : rang, bon et attestation. */
    public record Precedente(int rang, Bon bon, Optional<Acte> attestee) {
    }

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
        Objects.requireNonNull(livraison, "livraison");
        photos = List.copyOf(photos);
    }

    /** Première réception, sans photo (VF-10). */
    public ReceptionVue(UUID id, Bon bon, Suivi suivi, List<ConstatSaisi> constats, Optional<RemboursementVue> remboursement) {
        this(id, bon, suivi, constats, remboursement, Livraison.PREMIERE, List.of());
    }
}
