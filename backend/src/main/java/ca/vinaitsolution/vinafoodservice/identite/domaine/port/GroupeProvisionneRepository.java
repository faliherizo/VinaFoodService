package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;
import java.util.Set;

/** Groupes provisionnés par SCIM, leurs membres et leurs rôles liés (ENF-09, ADR 0111). */
public interface GroupeProvisionneRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomGroupeDejaUtilise si le nom est pris */
    void ajouter(GroupeProvisionne groupe);

    /** Remplace description, membres et rôles. @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomGroupeDejaUtilise */
    void mettreAJour(GroupeProvisionne groupe);

    Optional<GroupeProvisionne> charger(LocataireId locataire, GroupeProvisionneId id);

    void retirer(GroupeProvisionne groupe);

    /** Union des rôles liés aux groupes dont l'utilisateur est membre. */
    Set<RoleId> rolesDuMembre(LocataireId locataire, UtilisateurId utilisateur);

    /** Retire l'utilisateur de tous ses groupes. */
    void retirerDesGroupes(LocataireId locataire, UtilisateurId utilisateur);
}
