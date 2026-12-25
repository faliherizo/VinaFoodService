package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReferenceMenuVue;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Référentiels du tenant vus du menu (couche anticorruption) : valeurs, retirées comprises, du catalogue que le tenant a désigné pour
 * chaque usage ; aucun nom de catalogue n'est connu du logiciel (ADR 0005). Vide sans désignation.
 */
public interface ReferencesMenu {

    String ROLE_TYPES_REPAS = "menu.types-repas";
    String ROLE_FAMILLES = "menu.familles-aliments";

    /** Types de repas et familles d'aliments (rôles du menu) ; types de plat du bottin ; types de site de la structure (VF-90). */
    enum Usage {
        TYPES_REPAS,
        FAMILLES,
        TYPES_PLAT,
        TYPES_SITE
    }

    @ReferentielBorne
    List<ReferenceMenuVue> valeurs(LocataireId locataire, Usage usage);

    /** Identifiants des valeurs en vigueur, seules proposées à la saisie. */
    default Set<UUID> enVigueur(LocataireId locataire, Usage usage) {
        return valeurs(locataire, usage).stream().filter(ReferenceMenuVue::estEnVigueur).map(ReferenceMenuVue::id)
                .collect(Collectors.toSet());
    }
}
