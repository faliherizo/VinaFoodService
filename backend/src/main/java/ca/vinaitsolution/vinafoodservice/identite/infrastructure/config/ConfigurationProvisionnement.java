package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirProtectionAdministrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.EmettreJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.LierRolesGroupeGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ModifierGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ModifierUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ProvisionnerGroupeGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ProvisionnerUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RevoquerJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecretScim;
import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsAdministratives;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireProtectionAdministrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerGroupesProvisionnesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerRolesGroupesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerUtilisateursProvisionnesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.VerifierJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.service.DepotsProvisionnement;
import ca.vinaitsolution.vinafoodservice.identite.application.service.MembresProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.application.service.ProtectionSession;
import ca.vinaitsolution.vinafoodservice.identite.application.service.RecalculRolesProvisionnes;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Provisionnement SCIM, groupes provisionnés → rôles et protection de l'administration (VF-26, ADR 0111). */
@Configuration
public class ConfigurationProvisionnement {

    @Bean
    DepotsProvisionnement depotsProvisionnement(UtilisateurRepository utilisateurs, CompteProvisionneRepository comptes) {
        return new DepotsProvisionnement(utilisateurs, comptes);
    }

    @Bean
    RecalculRolesProvisionnes recalculRolesProvisionnes(GroupeProvisionneRepository groupes, AttributionFederationRepository attributions) {
        return new RecalculRolesProvisionnes(groupes, attributions);
    }

    @Bean
    MembresProvisionnes membresProvisionnes(CompteProvisionneRepository comptes) {
        return new MembresProvisionnes(comptes);
    }

    @Bean
    ProtectionSession protectionSession(ProtectionAdministrationRepository protections, PermissionsAdministratives catalogue) {
        return new ProtectionSession(protections, catalogue);
    }

    @Bean
    EmettreJetonScimGestionnaire emettreJetonScim(JetonScimRepository jetons, GenerateurSecretScim generateur, Horloge horloge) {
        return new EmettreJetonScimGestionnaire(jetons, generateur, horloge);
    }

    @Bean
    RevoquerJetonScimGestionnaire revoquerJetonScim(JetonScimRepository jetons) {
        return new RevoquerJetonScimGestionnaire(jetons);
    }

    @Bean
    VerifierJetonScimGestionnaire verifierJetonScim(JetonScimRepository jetons, RegistreLocataires registre) {
        return new VerifierJetonScimGestionnaire(jetons, registre);
    }

    @Bean
    ProvisionnerUtilisateurGestionnaire provisionnerUtilisateur(DepotsProvisionnement depots, IdentiteExterneRepository identites,
                                                                FournisseursIdentite fournisseurs, Ressources ressources) {
        return new ProvisionnerUtilisateurGestionnaire(depots, identites, fournisseurs, ressources.inscription());
    }

    /** Identifiants et plafond de licences, regroupés pour le câblage. */
    record Ressources(ProvisionnerUtilisateurGestionnaire.Ressources inscription) {
    }

    @Bean
    Ressources ressourcesProvisionnement(GenerateurIdentifiant identifiants, PlafondLicences plafond) {
        return new Ressources(new ProvisionnerUtilisateurGestionnaire.Ressources(identifiants, plafond));
    }

    @Bean
    ModifierUtilisateurProvisionneGestionnaire modifierUtilisateurProvisionne(DepotsProvisionnement depots, PlafondLicences plafond) {
        return new ModifierUtilisateurProvisionneGestionnaire(depots, plafond);
    }

    @Bean
    RetirerUtilisateurProvisionneGestionnaire retirerUtilisateurProvisionne(DepotsProvisionnement depots,
                                                                            RecalculRolesProvisionnes recalcul) {
        return new RetirerUtilisateurProvisionneGestionnaire(depots, recalcul);
    }

    @Bean
    ProvisionnerGroupeGestionnaire provisionnerGroupe(GroupeProvisionneRepository groupes, MembresProvisionnes membres,
                                                      GenerateurIdentifiant identifiants) {
        return new ProvisionnerGroupeGestionnaire(groupes, membres, identifiants);
    }

    @Bean
    ModifierGroupeProvisionneGestionnaire modifierGroupeProvisionne(GroupeProvisionneRepository groupes, MembresProvisionnes membres,
                                                                    RecalculRolesProvisionnes recalcul) {
        return new ModifierGroupeProvisionneGestionnaire(groupes, membres, recalcul);
    }

    @Bean
    RetirerGroupeProvisionneGestionnaire retirerGroupeProvisionne(GroupeProvisionneRepository groupes, RecalculRolesProvisionnes recalcul) {
        return new RetirerGroupeProvisionneGestionnaire(groupes, recalcul);
    }

    @Bean
    LierRolesGroupeGestionnaire lierRolesGroupe(GroupeProvisionneRepository groupes, RoleRepository roles,
                                                RecalculRolesProvisionnes recalcul,
                                                LierRolesGroupeGestionnaire.SeparationPouvoirs separation) {
        return new LierRolesGroupeGestionnaire(groupes, roles, recalcul, separation);
    }

    /** Séparation des pouvoirs sur la liaison des rôles d'un groupe (ADR 0037). */
    @Bean
    LierRolesGroupeGestionnaire.SeparationPouvoirs separationPouvoirsGroupes(UtilisateurRepository utilisateurs,
                                                                             RegistreLocataires registre) {
        return new LierRolesGroupeGestionnaire.SeparationPouvoirs(utilisateurs, registre);
    }

    @Bean
    DefinirProtectionAdministrationGestionnaire definirProtectionAdministration(ProtectionAdministrationRepository protections) {
        return new DefinirProtectionAdministrationGestionnaire(protections);
    }

    @Bean
    LireUtilisateurProvisionneGestionnaire lireUtilisateurProvisionne(ProvisionnementLecture lecture) {
        return new LireUtilisateurProvisionneGestionnaire(lecture);
    }

    @Bean
    ListerUtilisateursProvisionnesGestionnaire listerUtilisateursProvisionnes(ProvisionnementLecture lecture) {
        return new ListerUtilisateursProvisionnesGestionnaire(lecture);
    }

    @Bean
    LireGroupeProvisionneGestionnaire lireGroupeProvisionne(ProvisionnementLecture lecture) {
        return new LireGroupeProvisionneGestionnaire(lecture);
    }

    @Bean
    ListerGroupesProvisionnesGestionnaire listerGroupesProvisionnes(ProvisionnementLecture lecture) {
        return new ListerGroupesProvisionnesGestionnaire(lecture);
    }

    @Bean
    ListerRolesGroupesGestionnaire listerRolesGroupes(FederationLecture lecture) {
        return new ListerRolesGroupesGestionnaire(lecture);
    }

    @Bean
    LireJetonScimGestionnaire lireJetonScim(FederationLecture lecture) {
        return new LireJetonScimGestionnaire(lecture);
    }

    @Bean
    LireProtectionAdministrationGestionnaire lireProtectionAdministration(FederationLecture lecture) {
        return new LireProtectionAdministrationGestionnaire(lecture);
    }
}
