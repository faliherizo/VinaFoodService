package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Catégories, unités et allergènes du tenant (couche anticorruption vers referentiel) : valeurs, retirées comprises, du catalogue
 * que le tenant a désigné pour chaque usage ; aucun nom de catalogue n'est connu du logiciel (ADR 0005). Vide sans désignation.
 */
public interface ReferencesCatalogue {

    /** Usage d'un catalogue désigné, et le rôle de désignation qui le nomme dans referentiel. */
    enum Usage {
        CATEGORIES("catalogue.categories"),
        UNITES("catalogue.unites"),
        ALLERGENES("catalogue.allergenes");

        private final String role;

        Usage(String role) {
            this.role = role;
        }

        public String role() {
            return role;
        }
    }

    @ReferentielBorne
    List<ReferenceVue> valeurs(LocataireId locataire, Usage usage);

    /** Identifiants des valeurs en vigueur, seules proposées à la saisie. */
    default Set<UUID> enVigueur(LocataireId locataire, Usage usage) {
        return valeurs(locataire, usage).stream().filter(ReferenceVue::estEnVigueur).map(ReferenceVue::id).collect(Collectors.toSet());
    }
}
