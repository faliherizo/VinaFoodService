package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.RoleTenantVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Rôles du tenant et sujets de leurs membres actifs (VF-50), en SQL dans la portée du tenant : la même règle que la résolution des
 * permissions (attribution d'un rôle à un compte actif, toute portée et toute source confondues).
 */
@Component
public class RolesAttribuesAdaptateur implements RolesAttribues {

    static final String ROLES = "SELECT id, nom FROM identite.role WHERE locataire_id = :locataire ORDER BY nom, id";
    static final String MEMBRES = """
            SELECT DISTINCT a.role_id, u.sujet FROM identite.attribution a
            JOIN identite.utilisateur u ON u.locataire_id = a.locataire_id AND u.id = a.utilisateur_id
            WHERE a.locataire_id = :locataire AND u.est_actif AND a.role_id IN (:roles)
            ORDER BY a.role_id, u.sujet LIMIT :limite""";
    static final String ROLES_DU_SUJET = """
            SELECT DISTINCT a.role_id FROM identite.attribution a
            JOIN identite.utilisateur u ON u.locataire_id = a.locataire_id AND u.id = a.utilisateur_id
            WHERE a.locataire_id = :locataire AND u.est_actif AND u.sujet = :sujet""";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public RolesAttribuesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleTenantVue> roles(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(ROLES).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new RoleTenantVue(ligne.getObject("id", UUID.class), ligne.getString("nom"))).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Set<String>> membres(LocataireId locataire, Set<UUID> roles) {
        if (roles.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<UUID, Set<String>> membres = new HashMap<>();
        jdbc.sql(MEMBRES).param("locataire", locataire.valeur()).param("roles", roles).param("limite", MEMBRES_MAX)
                .query((ligne, rang) -> Map.entry(ligne.getObject("role_id", UUID.class), ligne.getString("sujet"))).list()
                .forEach(membre -> membres.computeIfAbsent(membre.getKey(), role -> new HashSet<>()).add(membre.getValue()));
        return membres;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> rolesDe(LocataireId locataire, Acteur acteur) {
        portee.appliquer(locataire);
        return Set.copyOf(jdbc.sql(ROLES_DU_SUJET).param("locataire", locataire.valeur()).param("sujet", acteur.sujet())
                .query(UUID.class).list());
    }
}
