package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinafoodservice.identite.doublure.PersonnesHabiliteesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Set;
import java.util.UUID;

/** Contrat du port publié des personnes habilitées contre l'adaptateur SQL et PostgreSQL réel (RLS forcée). */
class PersonnesHabiliteesAdaptateurTest extends IntegrationPostgres implements PersonnesHabiliteesContrat {

    @Autowired
    private PersonnesHabilitees port;

    @Override
    public PersonnesHabilitees port() {
        return port;
    }

    @Override
    public UUID inscrire(LocataireId locataire, String nom, boolean estActif, Set<String> permissions) {
        UUID utilisateur = UUID.randomUUID();
        UUID role = UUID.randomUUID();
        proprietaire().sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (?, ?, ?, ?, ?)")
                .params(locataire.valeur(), utilisateur, "sujet-" + utilisateur, nom, estActif).update();
        proprietaire().sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (?, ?, ?, ?)")
                .params(locataire.valeur(), role, "R-" + role.toString().substring(0, 8), "Rôle d'essai").update();
        permissions.forEach(permission -> proprietaire().sql("INSERT INTO identite.permission_role (locataire_id, role_id, permission) "
                + "VALUES (?, ?, ?)").params(locataire.valeur(), role, permission).update());
        proprietaire().sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id) VALUES (?, ?, ?, ?)")
                .params(locataire.valeur(), UUID.randomUUID(), utilisateur, role).update();
        return utilisateur;
    }
}
