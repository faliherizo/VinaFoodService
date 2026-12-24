package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.AttributionDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.RoleDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.UtilisateurDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AttributionJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.PermissionRoleJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.RoleJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.IdentitePersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class AccesLectureAdaptateur implements AccesLecture {

    private final RoleDepot roles;
    private final UtilisateurDepot utilisateurs;
    private final AttributionDepot attributions;
    private final PorteeLocataire portee;

    public AccesLectureAdaptateur(RoleDepot roles, UtilisateurDepot utilisateurs, AttributionDepot attributions,
                                  PorteeLocataire portee) {
        this.roles = roles;
        this.utilisateurs = utilisateurs;
        this.attributions = attributions;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<RoleVue> roles(LocataireId locataire) {
        portee.appliquer(locataire);
        return roles.findFirst200ByLocataireIdOrderByCode(locataire.valeur()).stream()
                .map(IdentitePersistanceMappeur::roleVue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UtilisateurVue> utilisateurs(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<UtilisateurVue> page = utilisateurs.findByLocataireIdOrderBySujet(
                locataire.valeur(), PageRequest.of(pagination.page() - 1, pagination.taille()))
                .map(IdentitePersistanceMappeur::utilisateurVue);
        return new Page<>(page.getContent(), pagination.page(), pagination.taille(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UtilisateurVue> utilisateur(LocataireId locataire, UtilisateurId id) {
        portee.appliquer(locataire);
        return utilisateurs.findByLocataireIdAndId(locataire.valeur(), id.valeur())
                .map(IdentitePersistanceMappeur::utilisateurVue);
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<AttributionVue> attributions(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        List<AttributionJpa> lignes = attributions.findFirst200ByLocataireIdAndUtilisateurId(
                locataire.valeur(), utilisateur.valeur());
        Map<UUID, RoleJpa> parRole = rolesDe(locataire, lignes);
        return lignes.stream().map(ligne -> IdentitePersistanceMappeur.attributionVue(ligne,
                parRole.get(ligne.roleId()).code())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PermissionsEffectivesVue> permissionsDe(LocataireId locataire, String sujet) {
        portee.appliquer(locataire);
        return utilisateurs.findByLocataireIdAndSujet(locataire.valeur(), sujet)
                .filter(utilisateur -> utilisateur.estActif())
                .map(utilisateur -> effectives(locataire, attributions.findFirst200ByLocataireIdAndUtilisateurId(
                        locataire.valeur(), utilisateur.id())));
    }

    /** Permissions des rôles seulement : le rattachement reste non résolu, seule l'appartenance en vigueur le pose (ADR 0201). */
    private PermissionsEffectivesVue effectives(LocataireId locataire, List<AttributionJpa> lignes) {
        Map<UUID, RoleJpa> parRole = rolesDe(locataire, lignes);
        Set<String> toutLeTenant = new HashSet<>();
        Map<String, Set<UUID>> parInstallation = new HashMap<>();
        for (AttributionJpa ligne : lignes) {
            Set<String> accordees = parRole.get(ligne.roleId()).permissions().stream()
                    .map(PermissionRoleJpa::permission).collect(Collectors.toSet());
            if (ligne.installationId() == null) {
                toutLeTenant.addAll(accordees);
            } else {
                accordees.forEach(permission -> parInstallation.computeIfAbsent(permission, cle -> new HashSet<>())
                        .add(ligne.installationId()));
            }
        }
        return new PermissionsEffectivesVue(toutLeTenant, parInstallation);
    }

    private Map<UUID, RoleJpa> rolesDe(LocataireId locataire, List<AttributionJpa> lignes) {
        Set<UUID> identifiants = lignes.stream().map(AttributionJpa::roleId).collect(Collectors.toSet());
        return identifiants.isEmpty() ? Map.of()
                : roles.findByLocataireIdAndIdIn(locataire.valeur(), identifiants).stream()
                .collect(Collectors.toMap(RoleJpa::id, Function.identity()));
    }
}
