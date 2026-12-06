package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuPublieVue;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la tarification aux autres modules (VF-21, contrôle des prix facturés) : le prix convenu de chaque article au
 * contrat d'approvisionnement d'un fournisseur qui dessert un site, en vigueur à une date, avec sa tolérance (ADR 0112). Si deux
 * contrats couvrent la date, le plus récent fait foi. Identifiants bruts : aucun type du module ne traverse la frontière.
 */
public interface PrixConvenusPublies {

    /** Au plus {@value #ARTICLES_MAX} articles par lecture (le plafond des prix convenus d'un contrat). */
    int ARTICLES_MAX = 500;

    /** Fournisseur, site desservi et jour (de livraison) auxquels le contrat doit s'appliquer. */
    record Achat(UUID fournisseur, UUID site, LocalDate jour) {

        public Achat {
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
        }
    }

    /**
     * Prix convenu de chaque article qui en a un au jour ; un article sans prix convenu est absent.
     *
     * @throws IllegalArgumentException au-delà de {@value #ARTICLES_MAX} articles (jamais une lecture tronquée)
     */
    Map<UUID, PrixConvenuPublieVue> prixConvenus(LocataireId locataire, Achat achat, Set<UUID> articles);
}
