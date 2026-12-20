package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/**
 * Port commun publié par {@code inventaire} (VF-48, ADR 0176), comme {@link StocksInventaire} : déclaré dans {@code inventaire}, il
 * fermerait le cycle traiteur → inventaire → traiteur, l'inventaire étant abonné à la demande servie. Valeur des denrées sorties de l'inventaire d'un site pour une demande de traiteur
 * servie, au coût moyen pondéré de chaque sortie ({@code SORTIE_TRAITEUR}, ADR 0124), positive ou nulle. Aucune portée
 * d'utilisateur n'est appliquée : le lecteur vérifie la sienne.
 */
public interface SortiesTraiteurPubliees {

    /** Articles au plus d'une proposition de traiteur : la lecture reste bornée. */
    int ARTICLES_MAX = 30;

    /** @throws IllegalArgumentException au-delà de {@value #ARTICLES_MAX} articles (jamais une valeur tronquée) */
    BigDecimal valeur(LocataireId locataire, ServiceServi service);

    /** Site qui a servi, demande et nombre d'articles de sa proposition (rangs 0 à articles − 1). */
    record ServiceServi(UUID site, UUID demande, int articles) {

        public ServiceServi {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(demande, "demande");
        }
    }
}
