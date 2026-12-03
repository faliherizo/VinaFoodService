package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Formulaire et toutes ses versions (rédaction, publication). */
public record FormulaireVue(UUID id, String code, Map<String, String> libelles, List<VersionVue> versions) {

    /** Version : numéro, champs, auteur de la rédaction, auteur de la publication si publiée. */
    public record VersionVue(int numero, List<ChampVue> champs, String redigePar, Optional<String> publiePar) {

        public VersionVue {
            champs = List.copyOf(champs);
        }
    }

    public FormulaireVue {
        libelles = Map.copyOf(libelles);
        versions = List.copyOf(versions);
    }
}
