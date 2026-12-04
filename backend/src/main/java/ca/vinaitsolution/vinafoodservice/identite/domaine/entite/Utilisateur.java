package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurDejaActif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurDejaDesactive;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomAffiche;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PorteeAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Objects;

/**
 * Utilisateur inscrit par le tenant (MT-07). Invariants : désactivé, il n'a aucune permission ; on ne désactive pas un
 * utilisateur désactivé ni ne réactive un utilisateur actif ; ses attributions ne visent que des rôles de son tenant.
 */
public final class Utilisateur {

    private final UtilisateurId id;
    private final LocataireId locataire;
    private IdentiteUtilisateur identite;
    private boolean actif;

    public Utilisateur(UtilisateurId id, LocataireId locataire, IdentiteUtilisateur identite, boolean actif) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.identite = Objects.requireNonNull(identite, "identite");
        this.actif = actif;
    }

    public static Utilisateur inscrire(UtilisateurId id, LocataireId locataire, IdentiteUtilisateur identite) {
        return new Utilisateur(id, locataire, identite, true);
    }

    public Attribution attribuer(AttributionId attribution, Role role, PorteeAttribution portee) {
        if (!role.locataire().equals(locataire)) {
            throw new IllegalArgumentException("Rôle d'un autre tenant");
        }
        return new Attribution(attribution, locataire, new Attribution.Cible(id, role.id()), portee);
    }

    public void desactiver() {
        if (!actif) {
            throw new UtilisateurDejaDesactive();
        }
        actif = false;
    }

    public void reactiver() {
        if (actif) {
            throw new UtilisateurDejaActif();
        }
        actif = true;
    }

    /** Nom affiché changé par le répertoire du client (SCIM, ADR 0111) ; le sujet, clé stable des journaux, ne change pas. */
    public void renommer(NomAffiche nom) {
        identite = new IdentiteUtilisateur(identite.sujet(), nom);
    }

    public UtilisateurId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public IdentiteUtilisateur identite() {
        return identite;
    }

    public boolean estActif() {
        return actif;
    }
}
