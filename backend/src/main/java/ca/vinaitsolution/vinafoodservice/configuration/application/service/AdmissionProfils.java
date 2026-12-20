package ca.vinaitsolution.vinafoodservice.configuration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.validator.ProfilCompositionValidation;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Rôles admis dans un profil (VF-52) : ceux du tenant (identité), moins ceux déjà rattachés à un autre profil. */
public record AdmissionProfils(RolesAttribues roles) {

    public AdmissionProfils {
        Objects.requireNonNull(roles, "roles");
    }

    public ProfilCompositionValidation.Admis admis(LocataireId locataire, List<ProfilComposition> existants,
                                                   Optional<ProfilCompositionId> courant) {
        return new ProfilCompositionValidation.Admis(roles.roles(locataire).stream().map(RoleTenantVue::id).collect(Collectors.toSet()),
                existants.stream().filter(profil -> courant.map(id -> !id.equals(profil.id())).orElse(true))
                        .flatMap(profil -> profil.contenu().roles().stream()).collect(Collectors.toSet()));
    }
}
