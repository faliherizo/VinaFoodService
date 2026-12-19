package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeLotHorsLigneVue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Port publié à la synchronisation de la tablette (VF-40, ADR 0153, 0168) : les denrées en stock d'un site, téléchargées pour inscrire
 * hors ligne un lot reçu et sa péremption, puis l'inscription rejouée par la commande du module (portée, validation, stock hors lot).
 * Une inscription est un lot nouveau : aucune donnée lue n'est écrasée.
 */
public interface LotsHorsLigne {

    /** Permission d'écrire à l'inventaire du site, que le lecteur vérifie avant de télécharger (moindre privilège). */
    String PERMISSION = "inventaire.ecrire";

    /**
     * Denrées actives en stock au site (≤ 500, par nom) et leur unité principale ; aucune pour un site inconnu ou d'un autre tenant.
     * Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
     *
     * @param siteId identifiant (UUID textuel) du site
     */
    @ReferentielBorne
    List<DenreeLotHorsLigneVue> denrees(LocataireId locataire, String siteId);

    /**
     * Inscrit en lot une partie du stock hors lot au nom de l'auteur.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus de la commande du module
     */
    void inscrire(LocataireId locataire, Lot lot, Acteur auteur);

    /** Lot saisi hors ligne : site, denrée, quantité dans l'unité donnée, caractéristiques. */
    record Lot(UUID siteId, UUID denreeId, Quantite quantite, Caracteristiques caracteristiques) {

        public Lot {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(caracteristiques, "caracteristiques");
        }
    }

    /** Quantité et son unité. */
    record Quantite(Optional<BigDecimal> valeur, Optional<UUID> uniteId) {

        public Quantite {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(uniteId, "uniteId");
        }
    }

    /** Péremption (exigée par le module), numéro du fournisseur et lieu de stockage. */
    record Caracteristiques(Optional<LocalDate> peremption, Optional<String> numero, Optional<UUID> lieuId) {

        public Caracteristiques {
            Objects.requireNonNull(peremption, "peremption");
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(lieuId, "lieuId");
        }
    }
}
