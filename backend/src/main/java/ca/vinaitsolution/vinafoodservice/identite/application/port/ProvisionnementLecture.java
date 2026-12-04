package ca.vinaitsolution.vinafoodservice.identite.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;

/** Ressources SCIM du tenant lues par le client de provisionnement (ADR 0111) ; seuls les comptes provisionnés sont servis. */
public interface ProvisionnementLecture {

    Optional<UtilisateurProvisionneVue> utilisateur(LocataireId locataire, UtilisateurId utilisateur);

    Page<UtilisateurProvisionneVue> utilisateurs(LocataireId locataire, CriteresScim criteres);

    Optional<GroupeProvisionneVue> groupe(LocataireId locataire, GroupeProvisionneId groupe);

    Page<GroupeProvisionneVue> groupes(LocataireId locataire, CriteresScim criteres);
}
