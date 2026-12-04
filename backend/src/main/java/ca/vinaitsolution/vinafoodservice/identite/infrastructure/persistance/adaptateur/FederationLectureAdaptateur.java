package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.ProvisionnementSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lectures de l'administration de la fédération (ADR 0111) : état du jeton (jamais l'empreinte), groupes et rôles, protection. */
@Component
public class FederationLectureAdaptateur implements FederationLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public FederationLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EtatJetonScimVue> jeton(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.JETON_CHARGER).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new EtatJetonScimVue(ligne.getTimestamp("emis_le").toInstant())).optional();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GroupeRolesVue> groupes(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        List<GroupeRolesVue> elements = jdbc.sql(ProvisionnementSql.GROUPES_PAGE).param("locataire", locataire.valeur())
                .param("nom", null).param("externe", null).param("limite", pagination.taille())
                .param("decalage", pagination.decalage())
                .query((ligne, rang) -> new GroupeRolesVue(ligne.getObject("id", UUID.class), ligne.getString("nom"),
                        ligne.getLong("membres"), roles(locataire, ligne.getObject("id", UUID.class)))).list();
        long total = jdbc.sql(ProvisionnementSql.GROUPES_TOTAL).param("locataire", locataire.valeur()).param("nom", null)
                .param("externe", null).query(Long.class).single();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProtectionAdministrationVue> protection(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.PROTECTION_CHARGER).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new ProtectionAdministrationVue(ligne.getBoolean("second_facteur_exige"),
                        ligne.getString("preuve"))).optional();
    }

    private List<UUID> roles(LocataireId locataire, UUID groupe) {
        return jdbc.sql(ProvisionnementSql.ROLES).param("locataire", locataire.valeur()).param("groupe", groupe)
                .query(UUID.class).list();
    }
}
