package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ArticleRecuPublieVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par l'approvisionnement (VF-39, contrôles « réception supérieure à la commande » et « prix reçu hors de l'intervalle »,
 * EF-63) : les articles des réceptions attestées livrées sur une période, regroupés par site livré. Aucune portée d'utilisateur n'est
 * appliquée : le lecteur vérifie la sienne.
 */
public interface ArticlesRecusPublies {

    /** Articles rendus au plus par lecture. */
    int ARTICLES_MAX = 60_000;

    /**
     * Articles reçus, chaque liste triée par jour de livraison, numéro de commande puis denrée ; un site sans réception est absent.
     *
     * @throws IllegalArgumentException au-delà de {@value #ARTICLES_MAX} articles (jamais une lecture tronquée)
     */
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 31 jours ; ≤ 60 000 articles reçus")
    Map<UUID, List<ArticleRecuPublieVue>> articles(LocataireId locataire, Demande demande);

    /** Sites lus et jours de livraison, bornes incluses. */
    record Demande(Set<UUID> sites, LocalDate du, LocalDate au) {

        public Demande {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }
}
