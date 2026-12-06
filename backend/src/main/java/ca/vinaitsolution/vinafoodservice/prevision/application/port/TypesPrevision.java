package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Types utiles à la prévision (couche anticorruption vers referentiel, ADR 0005) : les valeurs, retirées comprises, du catalogue
 * que le tenant a désigné pour chaque rôle ; vide si le rôle n'est pas désigné.
 */
public interface TypesPrevision {

    String ROLE_REPAS = "prevision.types-repas";
    String ROLE_TRAVAUX = "prevision.types-travaux";
    String ROLE_EVENEMENT = "prevision.types-evenement";
    /** Types de plat des recettes (VF-17) : la popularité les lit dans le catalogue qui classe les mets, jamais dans un autre. */
    String ROLE_PLATS = "recette.types-plat";

    /** Rôle du catalogue où se choisit le type d'un facteur de chaque nature. */
    Map<NatureFacteur, String> ROLES_DES_NATURES = Map.of(NatureFacteur.TRAVAUX, ROLE_TRAVAUX, NatureFacteur.EVENEMENT, ROLE_EVENEMENT);

    Optional<List<TypePrevisionVue>> types(LocataireId locataire, String role);
}
