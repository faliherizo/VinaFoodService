package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PersonneHabiliteeVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Comptes actifs détenant une permission par un rôle attribué (VM-09), en SQL dans la portée du tenant : la même règle que la
 * résolution des permissions (attribution → rôle → permission), toutes portées et toutes sources confondues.
 */
@Component
public class PersonnesHabiliteesAdaptateur implements PersonnesHabilitees {

    static final String HABILITES = """
            FROM identite.utilisateur u
            WHERE u.locataire_id = :locataire AND u.est_actif
              AND EXISTS (SELECT 1 FROM identite.attribution a JOIN identite.permission_role p
                          ON p.locataire_id = a.locataire_id AND p.role_id = a.role_id
                          WHERE a.locataire_id = u.locataire_id AND a.utilisateur_id = u.id AND p.permission = :permission)""";
    static final String PAGE = "SELECT u.id, u.sujet, u.nom_affiche " + HABILITES
            + " ORDER BY u.nom_affiche, u.id LIMIT :taille OFFSET :decalage";
    static final String TOTAL = "SELECT count(*) " + HABILITES;
    static final String PAR_ID = "SELECT u.id, u.sujet, u.nom_affiche " + HABILITES + " AND u.id = :id";

    private static final Pattern FORME_UUID = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PersonnesHabiliteesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PersonneHabiliteeVue> detenant(LocataireId locataire, String permission, Pagination pagination) {
        portee.appliquer(locataire);
        long total = jdbc.sql(TOTAL).param("locataire", locataire.valeur()).param("permission", permission).query(Long.class).single();
        List<PersonneHabiliteeVue> personnes = jdbc.sql(PAGE).param("locataire", locataire.valeur()).param("permission", permission)
                .param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> new PersonneHabiliteeVue(ligne.getObject("id", UUID.class), ligne.getString("sujet"),
                        ligne.getString("nom_affiche"))).list();
        return new Page<>(personnes, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PersonneHabiliteeVue> parId(LocataireId locataire, String utilisateurId, String permission) {
        if (utilisateurId == null || !FORME_UUID.matcher(utilisateurId).matches()) {
            return Optional.empty();
        }
        portee.appliquer(locataire);
        return jdbc.sql(PAR_ID).param("locataire", locataire.valeur()).param("permission", permission)
                .param("id", UUID.fromString(utilisateurId))
                .query((ligne, rang) -> new PersonneHabiliteeVue(ligne.getObject("id", UUID.class), ligne.getString("sujet"),
                        ligne.getString("nom_affiche"))).optional();
    }
}
