package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeHorsLigneVue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Port publié à la synchronisation de la tablette (VF-40, ADR 0153, 0168) : la journée de production d'un site, téléchargée pour être
 * saisie hors ligne, puis le registre de production d'un mets et l'inscription d'un surplus rejoués. Chaque saisie passe par la
 * commande du module (portée, validation, seuil d'écart) ; une production saisie par une autre personne après la lecture de la
 * tablette n'est jamais écrasée.
 */
public interface RegistresProductionHorsLigne {

    /** Permission d'enregistrer au site, que le lecteur vérifie avant de télécharger la journée (moindre privilège). */
    String PERMISSION = "production.enregistrer";

    /**
     * Types de repas en vigueur, productions du jour (≤ 1 000) et seuil d'écart du tenant ; aucune production pour un site inconnu,
     * mal formé ou d'un autre tenant. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
     *
     * @param siteId identifiant (UUID textuel) du site
     */
    @LectureComposeeBornee(borne = "un site, un jour : ≤ 1 000 productions ; types de repas du catalogue désigné")
    JourneeHorsLigneVue journee(LocataireId locataire, String siteId, LocalDate jour);

    /**
     * Portions d'un mets à un repas au nom de l'auteur.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre personne a saisi ce
     *         mets à ce repas après la lecture de la tablette
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus de la commande du module
     */
    void enregistrerProduction(LocataireId locataire, Production production, Acteur auteur);

    /**
     * Inscription d'un surplus au registre au nom de l'auteur ; chaque saisie est un surplus nouveau.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus de la commande du module
     */
    void enregistrerSurplus(LocataireId locataire, Surplus surplus, Acteur auteur);

    /** Site, jour et type de repas. */
    record Repas(UUID siteId, LocalDate jour, UUID typeRepasId) {

        public Repas {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
        }
    }

    /** Portions planifiées, produites et servies d'un mets ; motif d'un écart au-delà du seuil. */
    record Portions(BigDecimal planifiee, Optional<BigDecimal> produite, Optional<BigDecimal> servie, Optional<String> motifEcart) {

        public Portions {
            Objects.requireNonNull(produite, "produite");
            Objects.requireNonNull(servie, "servie");
            Objects.requireNonNull(motifEcart, "motifEcart");
        }
    }

    /** Production saisie hors ligne : repas, mets, portions et instant de la lecture des données du site. */
    record Production(Repas repas, UUID recetteId, Portions portions, Optional<Instant> luLe) {

        public Production {
            Objects.requireNonNull(repas, "repas");
            Objects.requireNonNull(recetteId, "recetteId");
            Objects.requireNonNull(portions, "portions");
            Objects.requireNonNull(luLe, "luLe");
        }
    }

    /** Surplus saisi hors ligne : repas, mets, portions, lieu de rangement et date limite (calculée sans valeur). */
    record Surplus(Repas repas, UUID recetteId, BigDecimal portions, Conservation conservation) {

        public Surplus {
            Objects.requireNonNull(repas, "repas");
            Objects.requireNonNull(recetteId, "recetteId");
            Objects.requireNonNull(conservation, "conservation");
        }
    }

    /** Lieu de rangement et date limite d'utilisation. */
    record Conservation(Optional<UUID> lieuId, Optional<LocalDate> utiliserAuPlusTard) {

        public Conservation {
            Objects.requireNonNull(lieuId, "lieuId");
            Objects.requireNonNull(utiliserAuPlusTard, "utiliserAuPlusTard");
        }
    }
}
