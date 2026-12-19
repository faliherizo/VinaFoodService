package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationHorsLigneVue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Port publié à la synchronisation de la tablette (VF-40, ADR 0153, 0168) : le registre de congélation d'un site, téléchargé pour être
 * tenu hors ligne, puis la mise au congélateur d'un surplus et sa sortie, rejouées par les commandes du module (portée, validation,
 * quantités disponibles). Une sortie inscrite par une autre personne après la lecture de la tablette rend la saisie en conflit.
 */
public interface CongelationsHorsLigne {

    /** Permission d'écrire au registre du site, que le lecteur vérifie avant de télécharger (moindre privilège). */
    String PERMISSION = "inventaire.ecrire";
    /** Permission de lire le registre du site, exigée en plus par les lectures du module. */
    String PERMISSION_LECTURE = "inventaire.lire";

    /**
     * Durées de conservation, surplus congelables (≤ 100) et surplus encore au congélateur (≤ 100, date limite croissante) du site.
     *
     * @param siteId identifiant (UUID textuel) du site
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier si le site est hors de la portée de lecture
     */
    @LectureComposeeBornee(borne = "un site : durées du tenant ; ≤ 100 surplus congelables ; ≤ 100 surplus au congélateur")
    CongelationHorsLigneVue registre(LocataireId locataire, String siteId);

    /**
     * Met au congélateur une partie d'un surplus au nom de l'auteur.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus de la commande du module
     */
    void congeler(LocataireId locataire, Congelation congelation, Acteur auteur);

    /**
     * Sort du congélateur une partie d'un surplus congelé au nom de l'auteur.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre personne en a sorti
     *         après la lecture de la tablette
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus de la commande du module
     */
    void sortir(LocataireId locataire, Sortie sortie, Acteur auteur);

    /** Surplus mis au congélateur : site, surplus, portions et rangement. */
    record Congelation(UUID siteId, UUID surplusId, Optional<BigDecimal> portions, Rangement rangement) {

        public Congelation {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(surplusId, "surplusId");
            Objects.requireNonNull(portions, "portions");
            Objects.requireNonNull(rangement, "rangement");
        }
    }

    /** Jour de congélation, durée de conservation, lieu de stockage et précision de l'emplacement. */
    record Rangement(Optional<LocalDate> congeleLe, Optional<UUID> dureeId, Optional<UUID> lieuId, Optional<String> precision) {

        public Rangement {
            Objects.requireNonNull(congeleLe, "congeleLe");
            Objects.requireNonNull(dureeId, "dureeId");
            Objects.requireNonNull(lieuId, "lieuId");
            Objects.requireNonNull(precision, "precision");
        }
    }

    /** Sortie d'un surplus congelé : inscription, portions sorties, instant de la lecture des données du site. */
    record Sortie(UUID congelationId, Optional<BigDecimal> portions, Optional<Instant> luLe) {

        public Sortie {
            Objects.requireNonNull(congelationId, "congelationId");
            Objects.requireNonNull(portions, "portions");
            Objects.requireNonNull(luLe, "luLe");
        }
    }
}
