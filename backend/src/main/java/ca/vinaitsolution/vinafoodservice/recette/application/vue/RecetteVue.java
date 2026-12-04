package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.List;

/** Fiche d'une recette : identification, numéros de l'active et du brouillon, version d'agrégat (ADR 0040) et historique. */
public record RecetteVue(RecetteResumeVue.Identification identification, RecetteResumeVue.Versions numeros, long version,
                         List<VersionResumeVue> versions) {

    public RecetteVue {
        versions = List.copyOf(versions);
    }
}
