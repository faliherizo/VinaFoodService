package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Valeur telle que listée et publiée aux autres modules. {@code estEnVigueur} : en vigueur au jour demandé <em>et</em> non
 * suspendue, donc proposée dans les listes de choix (MT-04 bis) ; {@code estSuspendue} : mise de côté par l'administrateur.
 */
public record ValeurCatalogueVue(UUID id, UUID catalogueId, String code, Map<String, String> libelles, int ordre,
                                 LocalDate effetDu, Optional<LocalDate> effetAu, boolean estEnVigueur, boolean estSuspendue) {

    public ValeurCatalogueVue {
        libelles = Map.copyOf(libelles);
    }
}
