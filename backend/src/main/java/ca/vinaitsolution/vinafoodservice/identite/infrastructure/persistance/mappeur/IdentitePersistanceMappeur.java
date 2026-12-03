package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DefinitionRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomAffiche;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PermissionsRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PorteeAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AttributionJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.PermissionRoleJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.RoleJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.UtilisateurJpa;

import java.util.Optional;
import java.util.stream.Collectors;

/** Entités JPA ⇄ agrégats et vues (le domaine reste sans annotation, ADR 0009). */
public final class IdentitePersistanceMappeur {

    private IdentitePersistanceMappeur() {
    }

    public static RoleJpa enregistrement(Role role) {
        return new RoleJpa(role);
    }

    public static Role role(RoleJpa ligne) {
        return new Role(new RoleId(ligne.id()), new LocataireId(ligne.locataireId()),
                new DefinitionRole(new CodeRole(ligne.code()), new NomRole(ligne.nom())),
                new PermissionsRole(ligne.permissions().stream().map(PermissionRoleJpa::permission)
                        .collect(Collectors.toSet())));
    }

    public static RoleVue roleVue(RoleJpa ligne) {
        return new RoleVue(ligne.id(), ligne.code(), ligne.nom(), ligne.permissions().stream()
                .map(PermissionRoleJpa::permission).collect(Collectors.toSet()));
    }

    public static UtilisateurJpa enregistrement(Utilisateur utilisateur) {
        return new UtilisateurJpa(utilisateur);
    }

    public static Utilisateur utilisateur(UtilisateurJpa ligne) {
        return new Utilisateur(new UtilisateurId(ligne.id()), new LocataireId(ligne.locataireId()),
                new IdentiteUtilisateur(new SujetUtilisateur(ligne.sujet()), new NomAffiche(ligne.nomAffiche())),
                ligne.estActif());
    }

    public static UtilisateurVue utilisateurVue(UtilisateurJpa ligne) {
        return new UtilisateurVue(ligne.id(), ligne.sujet(), ligne.nomAffiche(), ligne.estActif());
    }

    public static AttributionJpa enregistrement(Attribution attribution) {
        return new AttributionJpa(attribution);
    }

    public static Attribution attribution(AttributionJpa ligne) {
        return new Attribution(new AttributionId(ligne.id()), new LocataireId(ligne.locataireId()),
                new Attribution.Cible(new UtilisateurId(ligne.utilisateurId()), new RoleId(ligne.roleId())),
                new PorteeAttribution(Optional.ofNullable(ligne.installationId())));
    }

    public static AttributionVue attributionVue(AttributionJpa ligne, String codeRole) {
        return new AttributionVue(ligne.id(), ligne.roleId(), codeRole, Optional.ofNullable(ligne.installationId()));
    }
}
