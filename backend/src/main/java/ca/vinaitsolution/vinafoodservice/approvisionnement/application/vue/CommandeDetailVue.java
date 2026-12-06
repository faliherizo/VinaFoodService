package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Commande et ses lignes, telles que lues : en-tête (numéro, site, fournisseur, période, livraison), suivi (état, version, préparation,
 * soumission, décision, commentaire du retour, envoi) et lignes dans l'ordre des denrées.
 */
public record CommandeDetailVue(CommandeVue commande, Periode periode, Suivi suivi, List<LigneCommandeVue> lignes) {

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
    }

    public CommandeDetailVue nommee(Optional<String> site, Optional<String> fournisseur) {
        return new CommandeDetailVue(commande.nommee(site, fournisseur), periode, suivi, lignes);
    }

    public String etat() {
        return commande.bilan().etat();
    }
}
