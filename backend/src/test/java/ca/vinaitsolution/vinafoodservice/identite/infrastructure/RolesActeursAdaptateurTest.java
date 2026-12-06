package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.RolesActeursContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Contrat des rôles des auteurs contre PostgreSQL réel et la RLS du rôle applicatif. */
class RolesActeursAdaptateurTest extends IntegrationPostgres implements RolesActeursContrat {

    @Autowired
    private RolesActeurs roles;

    @Override
    public RolesActeurs roles() {
        return roles;
    }

    /** Hors RLS, par le propriétaire : une attribution par rôle, la seconde occurrence d'un même rôle à la portée d'un site. */
    @Override
    public void attribuer(LocataireId locataire, String sujet, List<String> noms) {
        JdbcClient base = proprietaire();
        UUID utilisateur = UUID.randomUUID();
        base.sql("INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif) VALUES (:t, :id, :sujet, 'Personne', true)")
                .param("t", locataire.valeur()).param("id", utilisateur).param("sujet", sujet).update();
        for (String nom : noms) {
            UUID role = UUID.nameUUIDFromBytes((locataire.valeur() + nom).getBytes(StandardCharsets.UTF_8));
            base.sql("INSERT INTO identite.role (locataire_id, id, code, nom) VALUES (:t, :id, :code, :nom) ON CONFLICT DO NOTHING")
                    .param("t", locataire.valeur()).param("id", role).param("code", "r-" + role.toString().substring(0, 8))
                    .param("nom", nom).update();
            base.sql("INSERT INTO identite.attribution (locataire_id, id, utilisateur_id, role_id, installation_id) "
                            + "VALUES (:t, :id, :utilisateur, :role, :installation)")
                    .param("t", locataire.valeur()).param("id", UUID.randomUUID()).param("utilisateur", utilisateur).param("role", role)
                    .param("installation", UUID.randomUUID()).update();
        }
    }
}
