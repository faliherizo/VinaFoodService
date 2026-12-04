package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.List;
import java.util.UUID;

/** Denrée telle que listée : nombre de fournisseurs distincts de ses articles actifs, allergènes déclarés. */
public record DenreeResumeVue(UUID id, String code, String nom, UUID categorieId, UUID unitePrincipaleId, int nombreFournisseurs,
                              List<AllergeneDenreeVue> allergenes, boolean estActive) {

    public DenreeResumeVue {
        allergenes = List.copyOf(allergenes);
    }
}
