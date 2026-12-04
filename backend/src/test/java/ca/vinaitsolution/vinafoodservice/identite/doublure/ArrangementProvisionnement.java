package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne.Description;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Données des suites de contrat des lectures du provisionnement (ADR 0111), écrites par les ports d'écriture. */
public interface ArrangementProvisionnement {

    JetonScimRepository jetons();

    CompteProvisionneRepository comptes();

    GroupeProvisionneRepository groupes();

    ProtectionAdministrationRepository protections();

    UtilisateurRepository utilisateurs();

    RoleRepository roles();

    default UtilisateurId compte(LocataireId locataire, String nom) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(locataire, "sujet-" + nom);
        utilisateurs().ajouter(utilisateur);
        comptes().ajouter(new CompteProvisionne(utilisateur.id(), locataire, new NomUtilisateurScim(nom),
                new IdentifiantExterneScim("oid-" + nom)));
        return utilisateur.id();
    }

    default RoleId role(LocataireId locataire, String code) {
        Role role = IdentiteFabrique.role(locataire, code, "menu.lire");
        roles().ajouter(role);
        return role.id();
    }

    default GroupeProvisionne groupe(LocataireId locataire, String nom, String externe, Set<UtilisateurId> membres) {
        GroupeProvisionne groupe = GroupeProvisionne.creer(new GroupeProvisionneId(UUID.randomUUID()), locataire,
                new Description(new NomGroupe(nom), Optional.ofNullable(externe).map(IdentifiantExterneScim::new)), membres);
        groupes().ajouter(groupe);
        return groupe;
    }
}
