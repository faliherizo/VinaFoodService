package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Offre du catalogue telle que la console l'affiche (MT-10 b) et son tarif (MT-10 c) ; codes de modules triés. */
public record OffreVue(UUID id, String code, String nom, List<String> modulesInclus, List<String> modulesOptionnels,
                       int licencesIncluses, Optional<Integer> plafondLicences, TarifVue tarif) {

    public OffreVue {
        modulesInclus = List.copyOf(modulesInclus);
        modulesOptionnels = List.copyOf(modulesOptionnels);
    }
}
