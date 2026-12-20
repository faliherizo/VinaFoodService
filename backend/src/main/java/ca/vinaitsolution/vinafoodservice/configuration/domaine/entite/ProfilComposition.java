package ca.vinaitsolution.vinafoodservice.configuration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContenuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Profil du tableau de bord du tenant (VF-52, EF-60, ADR 0180) : donnée du tenant — ni le nom ni les rôles ne sont figés dans le
 * code — qui compose le tableau de bord des personnes portant l'un de ses rôles. Versionné (ADR 0040) : une modification préparée
 * sur une autre version est refusée en nommant l'auteur de la version courante.
 */
public record ProfilComposition(LocataireId locataire, ProfilCompositionId id, ContenuProfil contenu, Revision revision) {

    /** Profils au plus par tenant (lecture bornée du choix du profil). */
    public static final int MAXIMUM = 20;

    public ProfilComposition {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(revision, "revision");
    }

    /** Remplace le contenu, sur la version lue par l'auteur de la modification. */
    public ProfilComposition modifier(ContenuProfil nouveau, Modification modification) {
        return new ProfilComposition(locataire, id, nouveau, revision.succeder(modification));
    }

    /** La personne qui porte ces rôles relève-t-elle de ce profil ? */
    public boolean concerne(Set<UUID> roles) {
        return !Collections.disjoint(contenu.roles(), roles);
    }
}
