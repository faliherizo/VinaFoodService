package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotEcheancePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionSurveilleeVue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié aux autres modules (VF-14, alertes métier EF-47) : ce que l'inventaire de plusieurs sites donne à surveiller — lots à
 * échéance (VF-12), produits congelés à leur date limite (EF-44) et positions des denrées avec leur dernier compte (VF-11). Chaque
 * lecture couvre tous les sites demandés en une requête par source (VF-34b, ADR 0163) et rend ses lignes regroupées par site. Sites
 * en texte : aucun type du domaine de l'inventaire ne traverse la frontière ; un site inconnu, mal formé ou d'un autre tenant ne
 * rend rien. Aucune portée d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface SurveillanceInventairePubliee {

    /** Lots ou inscriptions du registre au plus par site et par lecture : les plus proches de leur échéance. */
    int ECHEANCES_MAX = 100;

    /** Par site, les lots restants dont la péremption tombe au plus tard ce jour, du premier périmé au dernier. */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 lots, les premiers périmés")
    Map<String, List<LotEcheancePublieVue>> lotsAEcheance(LocataireId locataire, Set<String> sites, LocalDate auPlusTard);

    /** Par site, les produits encore au congélateur dont la date limite tombe au plus tard ce jour, par date limite croissante. */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 100 inscriptions du registre, les premières à échéance")
    Map<String, List<CongelationEcheancePublieVue>> congelationsAEcheance(LocataireId locataire, Set<String> sites, LocalDate auPlusTard);

    /**
     * Par site, les positions des denrées suivies, et de toute denrée dont le dernier compte s'écarte du théorique d'au moins le
     * pourcentage donné (aucune si aucun pourcentage n'est donné).
     *
     * @throws IllegalArgumentException au-delà de {@value Selection#DENREES_MAX} denrées suivies (jamais une liste tronquée)
     */
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions et derniers comptes")
    Map<String, List<PositionSurveilleeVue>> positions(LocataireId locataire, Set<String> sites, Selection selection);

    /** Denrées suivies (niveaux critiques) et écart minimal du dernier compte, en pourcentage (vide : aucun écart retenu). */
    record Selection(Set<UUID> denrees, Optional<BigDecimal> ecartMinimumPourcentage) {

        public static final int DENREES_MAX = 6_000;

        public Selection {
            denrees = Set.copyOf(denrees);
            Objects.requireNonNull(ecartMinimumPourcentage, "ecartMinimumPourcentage");
            if (denrees.size() > DENREES_MAX) {
                throw new IllegalArgumentException("au plus " + DENREES_MAX + " denrées suivies : " + denrees.size());
            }
        }
    }
}
