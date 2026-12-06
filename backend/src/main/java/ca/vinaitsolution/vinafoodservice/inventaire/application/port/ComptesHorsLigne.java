package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseHorsLigneVue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Port publié à la synchronisation de la tablette (VF-15, ADR 0153) : la prise d'inventaire en cours d'un site, téléchargée pour être
 * comptée hors ligne, et le compte rejoué d'une denrée. Le compte passe par la commande du module (portée, validation, seuil
 * d'écart) ; un compte inscrit par une autre personne après la lecture de la tablette n'est jamais écrasé.
 */
public interface ComptesHorsLigne {

    /** Permission de compter au site, que le lecteur vérifie avant de télécharger la prise (moindre privilège). */
    String PERMISSION = "inventaire.ecrire";

    /**
     * Prise en cours du site et ses lignes (≤ 6 000 denrées) ; vide sans prise en cours, pour un site inconnu, mal formé ou d'un
     * autre tenant. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
     *
     * @param siteId identifiant (UUID textuel) du site
     */
    @LectureComposeeBornee(borne = "une prise en cours au plus par site ; ses lignes (≤ 6 000 denrées)")
    Optional<PriseHorsLigneVue> priseEnCours(LocataireId locataire, String siteId);

    /**
     * Compte une denrée de la prise au nom de l'auteur.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si une autre personne a compté la
     *         denrée après la lecture de la tablette
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus de la commande du module : prise
     *         introuvable ou hors portée, prise terminée, validation
     */
    void compter(LocataireId locataire, Compte compte, Acteur auteur);

    /** Compte saisi hors ligne : prise, denrée, quantité dans l'unité donnée, confirmation d'un écart, instant de la lecture. */
    record Compte(UUID priseId, UUID denreeId, Quantite quantite, Optional<Instant> luLe) {

        public Compte {
            Objects.requireNonNull(priseId, "priseId");
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(luLe, "luLe");
        }
    }

    /** Quantité comptée, son unité et la confirmation d'un écart hors seuil (EF-63). */
    record Quantite(Optional<BigDecimal> valeur, Optional<UUID> uniteId, boolean estConfirmee) {

        public Quantite {
            Objects.requireNonNull(valeur, "valeur");
            Objects.requireNonNull(uniteId, "uniteId");
        }
    }
}
