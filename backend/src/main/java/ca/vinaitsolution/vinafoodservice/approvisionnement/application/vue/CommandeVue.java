package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Commande telle que listée : numéro, site et fournisseur (noms résolus à la lecture, vides si l'organisation ne les connaît plus),
 * livraison prévue, état enregistré, statut affiché (dérivé, VF-92), montant et nombre de lignes.
 */
public record CommandeVue(UUID id, String numero, Destination destination, LocalDate livraisonLe, Bilan bilan) {

    /** Site et fournisseur, avec leurs noms. */
    public record Destination(UUID siteId, Optional<String> site, UUID fournisseurId, Optional<String> fournisseur) {

        public Destination {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseurId, "fournisseurId");
            Objects.requireNonNull(fournisseur, "fournisseur");
        }

        public Destination nommee(Optional<String> nomSite, Optional<String> nomFournisseur) {
            return new Destination(siteId, nomSite, fournisseurId, nomFournisseur);
        }
    }

    /** État enregistré, montant, nombre de lignes et statut affiché. */
    public record Bilan(String etat, BigDecimal montant, int lignes, String statut) {

        public Bilan {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(montant, "montant");
            Objects.requireNonNull(statut, "statut");
        }

        /** Bilan dont le statut est l'état (commande sans réception ni échec d'envoi). */
        public Bilan(String etat, BigDecimal montant, int lignes) {
            this(etat, montant, lignes, etat);
        }
    }

    public CommandeVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(livraisonLe, "livraisonLe");
        Objects.requireNonNull(bilan, "bilan");
    }

    public CommandeVue nommee(Optional<String> site, Optional<String> fournisseur) {
        return new CommandeVue(id, numero, destination.nommee(site, fournisseur), livraisonLe, bilan);
    }
}
