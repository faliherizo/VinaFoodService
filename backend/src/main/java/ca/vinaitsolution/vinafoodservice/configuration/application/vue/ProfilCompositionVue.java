package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Profil du tableau de bord pour son administration (VF-52) : identifiant, nom, priorité, rôles, indicateurs et version. */
public record ProfilCompositionVue(UUID id, String nom, int priorite, List<UUID> roles, List<String> indicateurs, long version) {

    public ProfilCompositionVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        roles = List.copyOf(roles);
        indicateurs = List.copyOf(indicateurs);
    }
}
