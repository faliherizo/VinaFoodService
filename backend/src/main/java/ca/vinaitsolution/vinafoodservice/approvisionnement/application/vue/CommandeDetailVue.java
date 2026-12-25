package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande et ses lignes, telles que lues : en-tête (numéro, site, fournisseur, période, livraison), suivi (état, version, préparation,
 * soumission, décision, commentaire du retour, envoi), lignes dans l'ordre des denrées et ce qui suit l'envoi (VF-92).
 */
public record CommandeDetailVue(CommandeVue commande, Periode periode, Suivi suivi, List<LigneCommandeVue> lignes, Cycle cycle) {

    /**
     * Ce qui suit l'envoi (VF-92) : numéro de l'avenant courant, confirmation, annulation, échecs d'envoi par canal, et l'historique
     * des avenants du plus récent au plus ancien.
     */
    public record Cycle(int avenant, Optional<Confirmation> confirmation, Optional<Annulation> annulation, List<EchecEnvoi> echecs,
                        List<AvenantVue> avenants) {

        public static final Cycle AUCUN = new Cycle(0, Optional.empty(), Optional.empty(), List.of(), List.of());

        public Cycle {
            Objects.requireNonNull(confirmation, "confirmation");
            Objects.requireNonNull(annulation, "annulation");
            echecs = List.copyOf(echecs);
            avenants = List.copyOf(avenants);
        }

        public Cycle avec(List<AvenantVue> historique) {
            return new Cycle(avenant, confirmation, annulation, echecs, historique);
        }
    }

    /** Confirmation : origine ({@code INTERNE}, {@code FOURNISSEUR}), qui et quand. */
    public record Confirmation(String origine, Acte acte) {
    }

    /** Annulation : motif, qui et quand. */
    public record Annulation(String motif, Acte acte) {
    }

    /** Échec définitif de l'envoi par un canal ({@code COURRIEL}, {@code API}), daté. */
    public record EchecEnvoi(String canal, Instant le) {
    }

    /** Avenant : numéro, motif, qui et quand, lignes changées. */
    public record AvenantVue(int numero, String motif, Acte acte, List<Changement> lignes) {

        public AvenantVue {
            lignes = List.copyOf(lignes);
        }
    }

    /** Quantité commandée d'une denrée avant et après un avenant. */
    public record Changement(UUID denreeId, String denree, BigDecimal avant, BigDecimal apres) {
    }

    /** Jours de menus couverts. */
    public record Periode(LocalDate du, LocalDate au) {
    }

    /** Acte daté (sujet de la personne, instant). */
    public record Acte(String par, Instant le) {
    }

    /** Version et actes de la commande. */
    public record Suivi(long version, Acte preparation, Optional<Acte> soumission, Decision decision) {

        public Suivi {
            Objects.requireNonNull(preparation, "preparation");
            Objects.requireNonNull(soumission, "soumission");
            Objects.requireNonNull(decision, "decision");
        }
    }

    /** Dernière décision, commentaire d'un retour, moment de l'envoi. */
    public record Decision(Optional<Acte> acte, Optional<String> commentaire, Optional<Instant> envoyeeLe) {

        public static final Decision AUCUNE = new Decision(Optional.empty(), Optional.empty(), Optional.empty());

        public Decision {
            Objects.requireNonNull(acte, "acte");
            Objects.requireNonNull(commentaire, "commentaire");
            Objects.requireNonNull(envoyeeLe, "envoyeeLe");
        }
    }

    public CommandeDetailVue {
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(suivi, "suivi");
        lignes = List.copyOf(lignes);
        Objects.requireNonNull(cycle, "cycle");
    }

    /** Commande sans avenant, confirmation, annulation ni échec d'envoi. */
    public CommandeDetailVue(CommandeVue commande, Periode periode, Suivi suivi, List<LigneCommandeVue> lignes) {
        this(commande, periode, suivi, lignes, Cycle.AUCUN);
    }

    public CommandeDetailVue nommee(Optional<String> site, Optional<String> fournisseur) {
        return new CommandeDetailVue(commande.nommee(site, fournisseur), periode, suivi, lignes, cycle);
    }

    /** La même commande avec l'historique de ses avenants. */
    public CommandeDetailVue avecHistorique(List<AvenantVue> avenants) {
        return new CommandeDetailVue(commande, periode, suivi, lignes, cycle.avec(avenants));
    }

    /** Le bon a été émis : envoyé, confirmé, ou annulé après son envoi (le fournisseur le lit). */
    public boolean estEmise() {
        return suivi.decision().envoyeeLe().isPresent();
    }

    public String etat() {
        return commande.bilan().etat();
    }
}
