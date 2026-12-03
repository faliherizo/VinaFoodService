package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Tenant tel que le voit la console plateforme. */
public record LocataireVue(UUID id, String code, String nom, List<String> languesActives, String fuseauHoraire,
                           String administrateurInitial, Optional<String> motifSuspension) {

    public LocataireVue {
        languesActives = List.copyOf(languesActives);
    }

    public boolean estActif() {
        return motifSuspension.isEmpty();
    }
}
