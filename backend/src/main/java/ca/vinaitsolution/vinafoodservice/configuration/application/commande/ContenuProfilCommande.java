package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import java.util.List;
import java.util.Optional;

/** Profil du tableau de bord tel que demandé (VF-52) : nom, priorité, rôles (identifiants textuels) et indicateurs, dans l'ordre. */
public record ContenuProfilCommande(String nom, Optional<Integer> priorite, List<String> roles, List<String> indicateurs) {

    public ContenuProfilCommande {
        nom = nom == null ? "" : nom;
        priorite = priorite == null ? Optional.empty() : priorite;
        roles = roles == null ? List.of() : roles.stream().map(role -> role == null ? "" : role).toList();
        indicateurs = indicateurs == null ? List.of() : indicateurs.stream().map(nomIndicateur -> nomIndicateur == null ? "" : nomIndicateur)
                .toList();
    }
}
