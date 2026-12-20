package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Port publié à la synchronisation de la tablette (VF-15, ADR 0153) : les réceptions en cours d'un site, téléchargées pour être
 * constatées hors ligne, et le constat rejoué d'un article. Le constat passe par la commande du module (portée, validation, version
 * lue) : rien n'est écrit dans les tables de l'approvisionnement par un autre module.
 */
public interface ReceptionsHorsLigne {

    /** Permission de recevoir au site, que le lecteur vérifie avant de télécharger les réceptions (moindre privilège). */
    String PERMISSION = "approvisionnement.recevoir";

    /**
     * Au plus {@value #RECEPTIONS_MAX} réceptions en cours par site, les plus anciennes d'abord : au-delà, les plus récentes
     * attendent la synchronisation suivante (un site n'en a d'ordinaire qu'une ou deux à la fois).
     */
    int RECEPTIONS_MAX = 50;

    /**
     * Réceptions commencées et non attestées du site, avec leurs articles, le dernier constat de chacun et ce que l'avis de livraison
     * le plus récent de la commande en annonce (VF-55) ; vide pour un site inconnu, mal formé ou d'un autre tenant. Aucune portée
     * d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
     *
     * @param siteId identifiant (UUID textuel) du site
     */
    @LectureComposeeBornee(borne = "≤ 50 réceptions en cours d'un site ; leurs articles (≤ 1 par denrée commandée) ; "
            + "l'avis le plus récent de chacune")
    List<ReceptionHorsLigneVue> enCours(LocataireId locataire, String siteId);

    /**
     * Constate un article sur la version lue de la réception, au nom de l'auteur.
     *
     * @return la version de la réception après le constat
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier refus de la commande du module : réception
     *         introuvable ou hors portée, validation, version dépassée ({@code ModificationConcurrente}), réception attestée
     */
    long constater(LocataireId locataire, Constat constat, Acteur auteur);

    /** Article constaté hors ligne : commande, denrée, version lue de la réception et saisie. */
    record Constat(UUID commandeId, UUID denreeId, long versionLue, Saisie saisie) {

        public Constat {
            Objects.requireNonNull(commandeId, "commandeId");
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(saisie, "saisie");
        }
    }

    /** Quantité livrée, conformité (sinon motif et quantité retournée), date de péremption et numéro de lot du fournisseur inscrits. */
    record Saisie(Optional<BigDecimal> livree, boolean estConforme, Retour retour, Optional<LocalDate> peremption, Optional<String> lot) {

        public Saisie {
            Objects.requireNonNull(livree, "livree");
            Objects.requireNonNull(retour, "retour");
            Objects.requireNonNull(peremption, "peremption");
            Objects.requireNonNull(lot, "lot");
        }
    }

    /** Motif et quantité rendue au livreur d'un article non conforme ; vides pour un article conforme. */
    record Retour(Optional<UUID> motifId, Optional<BigDecimal> quantite) {

        public static final Retour AUCUN = new Retour(Optional.empty(), Optional.empty());

        public Retour {
            Objects.requireNonNull(motifId, "motifId");
            Objects.requireNonNull(quantite, "quantite");
        }
    }
}
