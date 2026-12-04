package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeMembresGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeRolesGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Collection;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Groupe du répertoire du client poussé par SCIM (ENF-09, ADR 0111). Le répertoire décide de ses membres ; l'administration du tenant
 * lui lie des rôles. Invariants : au plus {@value #MEMBRES_MAXIMUM} membres et {@value #ROLES_MAXIMUM} rôles.
 */
public final class GroupeProvisionne {

    public static final int MEMBRES_MAXIMUM = 10_000;
    public static final int ROLES_MAXIMUM = 50;

    /** Nom et identifiant externe : ce que le répertoire décrit du groupe. */
    public record Description(NomGroupe nom, Optional<IdentifiantExterneScim> identifiantExterne) {

        public Description {
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(identifiantExterne, "identifiantExterne");
        }
    }

    /** Membres (comptes provisionnés) et rôles liés. */
    public record Composition(Set<UtilisateurId> membres, Set<RoleId> roles) {

        public Composition {
            membres = Set.copyOf(membres);
            roles = Set.copyOf(roles);
        }
    }

    private final GroupeProvisionneId id;
    private final LocataireId locataire;
    private Description description;
    private final Set<UtilisateurId> membres;
    private final Set<RoleId> roles;

    public GroupeProvisionne(GroupeProvisionneId id, LocataireId locataire, Description description, Composition composition) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.description = Objects.requireNonNull(description, "description");
        this.membres = new HashSet<>(composition.membres());
        this.roles = new HashSet<>(composition.roles());
        borner();
    }

    /** Groupe neuf : ses membres, aucun rôle (l'administration du tenant les lie ensuite). */
    public static GroupeProvisionne creer(GroupeProvisionneId id, LocataireId locataire, Description description,
                                          Set<UtilisateurId> membres) {
        return new GroupeProvisionne(id, locataire, description, new Composition(membres, Set.of()));
    }

    public void decrire(Description nouvelle) {
        description = Objects.requireNonNull(nouvelle, "nouvelle");
    }

    public void ajouterMembres(Collection<UtilisateurId> ajoutes) {
        membres.addAll(ajoutes);
        borner();
    }

    public void retirerMembres(Collection<UtilisateurId> retires) {
        membres.removeAll(Set.copyOf(retires));
    }

    public void remplacerMembres(Collection<UtilisateurId> nouveaux) {
        membres.clear();
        membres.addAll(nouveaux);
        borner();
    }

    public void lierRoles(Set<RoleId> lies) {
        if (lies.size() > ROLES_MAXIMUM) {
            throw new TropDeRolesGroupe();
        }
        roles.clear();
        roles.addAll(lies);
    }

    private void borner() {
        if (membres.size() > MEMBRES_MAXIMUM) {
            throw new TropDeMembresGroupe();
        }
        if (roles.size() > ROLES_MAXIMUM) {
            throw new TropDeRolesGroupe();
        }
    }

    public GroupeProvisionneId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Description description() {
        return description;
    }

    public Set<UtilisateurId> membres() {
        return Set.copyOf(membres);
    }

    public Set<RoleId> roles() {
        return Set.copyOf(roles);
    }
}
