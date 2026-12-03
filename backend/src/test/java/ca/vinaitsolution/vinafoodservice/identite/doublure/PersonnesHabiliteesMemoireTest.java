package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue;

import java.util.Set;
import java.util.UUID;

/** Contrat du port publié des personnes habilitées contre la doublure en mémoire. */
class PersonnesHabiliteesMemoireTest implements PersonnesHabiliteesContrat {

    private final PersonnesHabiliteesMemoire memoire = new PersonnesHabiliteesMemoire();

    @Override
    public PersonnesHabilitees port() {
        return memoire;
    }

    @Override
    public UUID inscrire(LocataireId locataire, String nom, boolean estActif, Set<String> permissions) {
        UUID id = UUID.randomUUID();
        memoire.inscrire(new PersonnesHabiliteesMemoire.Compte(locataire, new PersonneHabiliteeVue(id, "sujet-" + id, nom), estActif,
                permissions));
        return id;
    }
}
