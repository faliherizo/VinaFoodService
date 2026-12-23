package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PlafondLicences;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AttribuerRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ChangerEtatUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.CreerRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.InscrireUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerAttributionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.InstallationsDuTenant;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.application.port.PermissionsConnues;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerAttributionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerPermissionsConnuesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerRolesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerUtilisateursGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ResoudrePermissionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.validator.AttribuerRoleValidator;
import ca.vinaitsolution.vinafoodservice.identite.application.validator.CreerRoleValidator;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationIdentite {

    /** Jour de l'horloge : datation et résolution des appartenances (ADR 0201). */
    private final Horloge horloge;

    public ConfigurationIdentite(Horloge horloge) {
        this.horloge = horloge;
    }

    @Bean
    CreerRoleGestionnaire creerRoleGestionnaire(PermissionsConnues permissions, RoleRepository roles,
                                                GenerateurIdentifiant generateur) {
        return new CreerRoleGestionnaire(new CreerRoleValidator(permissions), roles, generateur);
    }

    @Bean
    InscrireUtilisateurGestionnaire inscrireUtilisateurGestionnaire(UtilisateurRepository utilisateurs,
                                                                    GenerateurIdentifiant generateur, PlafondLicences plafond) {
        return new InscrireUtilisateurGestionnaire(utilisateurs, generateur, plafond);
    }

    @Bean
    ChangerEtatUtilisateurGestionnaire changerEtatUtilisateurGestionnaire(UtilisateurRepository utilisateurs,
                                                                          PlafondLicences plafond) {
        return new ChangerEtatUtilisateurGestionnaire(utilisateurs, plafond);
    }

    @Bean
    AttribuerRoleValidator attribuerRoleValidator(UtilisateurRepository utilisateurs, RoleRepository roles,
                                                  InstallationsDuTenant installations, RegistreLocataires registre) {
        return new AttribuerRoleValidator(utilisateurs, roles, installations, registre);
    }

    @Bean
    AttribuerRoleGestionnaire attribuerRoleGestionnaire(AttribuerRoleValidator validator,
                                                        AttributionRepository attributions,
                                                        GenerateurIdentifiant generateur) {
        return new AttribuerRoleGestionnaire(validator, attributions, generateur);
    }

    @Bean
    RetirerAttributionGestionnaire retirerAttributionGestionnaire(AttributionRepository attributions) {
        return new RetirerAttributionGestionnaire(attributions);
    }

    @Bean
    ListerPermissionsConnuesGestionnaire listerPermissionsConnuesGestionnaire(PermissionsConnues permissions) {
        return new ListerPermissionsConnuesGestionnaire(permissions);
    }

    @Bean
    ListerRolesGestionnaire listerRolesGestionnaire(AccesLecture lecture) {
        return new ListerRolesGestionnaire(lecture);
    }

    @Bean
    ListerUtilisateursGestionnaire listerUtilisateursGestionnaire(AccesLecture lecture) {
        return new ListerUtilisateursGestionnaire(lecture);
    }

    @Bean
    ListerAttributionsGestionnaire listerAttributionsGestionnaire(AccesLecture lecture) {
        return new ListerAttributionsGestionnaire(lecture);
    }

    @Bean
    ResoudrePermissionsGestionnaire resoudrePermissionsGestionnaire(AccesLecture lecture, RegistreLocataires registre,
                                                                    AppartenanceOrganisationLecture appartenances,
                                                                    OrganisationsPartenaires organisations) {
        return new ResoudrePermissionsGestionnaire(lecture, registre,
                new ResoudrePermissionsGestionnaire.Appartenances(appartenances, organisations, horloge));
    }

    @Bean
    DefinirOrganisationUtilisateurGestionnaire definirOrganisationUtilisateurGestionnaire(UtilisateurRepository utilisateurs,
                                                                                          AppartenanceOrganisationRepository appartenances,
                                                                                          OrganisationsPartenaires organisations,
                                                                                          GenerateurIdentifiant generateur) {
        return new DefinirOrganisationUtilisateurGestionnaire(utilisateurs, appartenances, organisations,
                new DefinirOrganisationUtilisateurGestionnaire.Services(generateur, horloge));
    }

    @Bean
    RetirerOrganisationUtilisateurGestionnaire retirerOrganisationUtilisateurGestionnaire(UtilisateurRepository utilisateurs,
                                                                                          AppartenanceOrganisationRepository appartenances) {
        return new RetirerOrganisationUtilisateurGestionnaire(utilisateurs, appartenances, horloge);
    }

    @Bean
    LireOrganisationUtilisateurGestionnaire lireOrganisationUtilisateurGestionnaire(AccesLecture utilisateurs,
                                                                                    AppartenanceOrganisationLecture appartenances) {
        return new LireOrganisationUtilisateurGestionnaire(utilisateurs, appartenances, horloge);
    }
}
