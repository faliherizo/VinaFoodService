package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Appartenance en vigueur d'un utilisateur au jour de la lecture (vide : aucun accès), et son historique daté (ADR 0201). */
public record OrganisationUtilisateurVue(Optional<AppartenanceVue> enVigueur, List<AppartenanceVue> historique) {

    public OrganisationUtilisateurVue {
        Objects.requireNonNull(enVigueur, "enVigueur");
        historique = List.copyOf(historique);
    }
}
