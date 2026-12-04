package ca.vinaitsolution.vinafoodservice.identite.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Optional;
import java.util.Set;

/** Comptes provisionnés par SCIM (ENF-08, ADR 0111). */
public interface CompteProvisionneRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomUtilisateurDejaUtilise nom ou identifiant pris */
    void ajouter(CompteProvisionne compte);

    /** @throws ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomUtilisateurDejaUtilise nom déjà pris */
    void mettreAJour(CompteProvisionne compte);

    Optional<CompteProvisionne> charger(LocataireId locataire, UtilisateurId utilisateur);

    void retirer(CompteProvisionne compte);

    /** Parmi ces utilisateurs, ceux qui sont des comptes provisionnés du tenant. */
    Set<UtilisateurId> provisionnesParmi(LocataireId locataire, Set<UtilisateurId> utilisateurs);
}
