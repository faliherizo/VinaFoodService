package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Popularité prévue des repas d'un cycle (couche anticorruption vers la prévision, VF-17) : une par repas demandé, dans l'ordre de la
 * demande ; rien n'est enregistré. Au plus 500 repas par demande, sinon refus explicite.
 */
public interface PopularitesMenu {

    List<PopulariteRepasVue> popularites(LocataireId locataire, SiteId site, List<RepasAEstimer> repas);

    /** Repas du cycle, date où il sera servi et types de plat offerts ensemble. */
    record RepasAEstimer(RepasDuCycle repas, LocalDate jour, Set<TypePlatId> typesPlat) {

        public RepasAEstimer {
            Objects.requireNonNull(repas, "repas");
            Objects.requireNonNull(jour, "jour");
            typesPlat = Set.copyOf(typesPlat);
        }
    }
}
