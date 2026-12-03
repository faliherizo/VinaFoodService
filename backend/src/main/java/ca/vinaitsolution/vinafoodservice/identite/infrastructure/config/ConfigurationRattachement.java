package ca.vinaitsolution.vinafoodservice.identite.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur.GenerateurInvitationAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AccepterInvitationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DetacherIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.InviterUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RattacherIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurInvitation;
import ca.vinaitsolution.vinafoodservice.identite.application.port.IdentitesExternesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.RattachementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerIdentitesExternesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ResoudreRattachementGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.InvitationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Rattachement des identités externes (MT-12 a). */
@Configuration
public class ConfigurationRattachement {

    private final Horloge horloge;

    public ConfigurationRattachement(Horloge horloge) {
        this.horloge = horloge;
    }

    @Bean
    RattacherIdentiteGestionnaire rattacherIdentiteGestionnaire(UtilisateurRepository utilisateurs, IdentiteExterneRepository identites,
                                                                FournisseursIdentite fournisseurs, GenerateurIdentifiant generateur) {
        return new RattacherIdentiteGestionnaire(utilisateurs, identites, fournisseurs, generateur);
    }

    @Bean
    DetacherIdentiteGestionnaire detacherIdentiteGestionnaire(IdentiteExterneRepository identites) {
        return new DetacherIdentiteGestionnaire(identites);
    }

    @Bean
    InviterUtilisateurGestionnaire inviterUtilisateurGestionnaire(UtilisateurRepository utilisateurs, InvitationRepository invitations,
                                                                  GenerateurInvitation generateur, Horloge horloge) {
        return new InviterUtilisateurGestionnaire(utilisateurs, invitations, generateur, horloge);
    }

    @Bean
    AccepterInvitationGestionnaire accepterInvitationGestionnaire(InvitationRepository invitations, IdentiteExterneRepository identites,
                                                                  GenerateurInvitation codes, GenerateurIdentifiant generateur) {
        return new AccepterInvitationGestionnaire(invitations, identites, codes, new AccepterInvitationGestionnaire.Services(generateur,
                horloge));
    }

    @Bean
    GenerateurInvitation generateurInvitation() {
        return new GenerateurInvitationAdaptateur(GenerateurInvitationAdaptateur.SHA_256);
    }

    @Bean
    ListerIdentitesExternesGestionnaire listerIdentitesExternesGestionnaire(AccesLecture acces, IdentitesExternesLecture lecture) {
        return new ListerIdentitesExternesGestionnaire(acces, lecture);
    }

    @Bean
    ResoudreRattachementGestionnaire resoudreRattachementGestionnaire(RattachementLecture rattachements, RegistreLocataires registre) {
        return new ResoudreRattachementGestionnaire(rattachements, registre);
    }
}
