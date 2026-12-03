package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** Doublure du port publié des personnes habilitées (VM-09) : comptes inscrits avec leurs permissions et leur état. */
public final class PersonnesHabiliteesMemoire implements PersonnesHabilitees {

    private final List<Compte> comptes = new ArrayList<>();

    /** Compte du tenant : identifiant, sujet, nom affiché, actif, permissions accordées par ses rôles. */
    public record Compte(LocataireId locataire, PersonneHabiliteeVue personne, boolean estActif, Set<String> permissions) {
    }

    public void inscrire(Compte compte) {
        comptes.add(compte);
    }

    @Override
    public Page<PersonneHabiliteeVue> detenant(LocataireId locataire, String permission, Pagination pagination) {
        List<PersonneHabiliteeVue> habilitees = habilitees(locataire, permission)
                .sorted(Comparator.comparing(PersonneHabiliteeVue::nomAffiche).thenComparing(PersonneHabiliteeVue::id)).toList();
        return new Page<>(habilitees.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), habilitees.size());
    }

    @Override
    public Optional<PersonneHabiliteeVue> parId(LocataireId locataire, String utilisateurId, String permission) {
        return habilitees(locataire, permission).filter(personne -> personne.id().toString().equals(utilisateurId)).findFirst();
    }

    private Stream<PersonneHabiliteeVue> habilitees(LocataireId locataire, String permission) {
        return comptes.stream().filter(compte -> compte.locataire().equals(locataire) && compte.estActif()
                && compte.permissions().contains(permission)).map(Compte::personne);
    }

    /** Compte actif portant ces permissions. */
    public static Compte actif(LocataireId locataire, String sujet, String nom, Set<String> permissions) {
        return new Compte(locataire, new PersonneHabiliteeVue(UUID.randomUUID(), sujet, nom), true, permissions);
    }
}
