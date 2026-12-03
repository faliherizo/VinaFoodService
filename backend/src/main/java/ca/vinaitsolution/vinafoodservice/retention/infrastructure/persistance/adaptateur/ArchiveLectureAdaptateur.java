package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.retention.application.port.ArchiveLecture;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.ContenuArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.application.vue.DocumentArchiveVue;
import ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.sql.ArchiveSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/** Archive du tenant en lecture (MT-08 c) : liste paginée sans contenu, contenu d'un document à la demande. */
@Repository
public class ArchiveLectureAdaptateur implements ArchiveLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ArchiveLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DocumentArchiveVue> lister(LocataireId locataire, Optional<String> categorie, Pagination pagination) {
        portee.appliquer(locataire);
        String filtre = categorie.isPresent() ? ArchiveSql.CATEGORIE : "";
        long total = parametres(jdbc.sql(ArchiveSql.DENOMBREMENT + filtre), locataire, categorie).query(Long.class).single();
        return new Page<>(parametres(jdbc.sql(ArchiveSql.LISTE + filtre + ArchiveSql.PAGE), locataire, categorie)
                .param("limite", pagination.taille()).param("decalage", (pagination.page() - 1) * pagination.taille())
                .query((ligne, rang) -> document(ligne)).list(), pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContenuArchiveVue> contenu(LocataireId locataire, String document) {
        portee.appliquer(locataire);
        return jdbc.sql(ArchiveSql.CONTENU).param("locataire", locataire.valeur()).param("document", UUID.fromString(document))
                .query((ligne, rang) -> new ContenuArchiveVue(document(ligne), ligne.getString("contenu"))).optional();
    }

    private static JdbcClient.StatementSpec parametres(JdbcClient.StatementSpec requete, LocataireId locataire, Optional<String> categorie) {
        JdbcClient.StatementSpec complete = requete.param("locataire", locataire.valeur());
        return categorie.map(valeur -> complete.param("categorie", valeur)).orElse(complete);
    }

    private static DocumentArchiveVue document(ResultSet ligne) throws SQLException {
        return new DocumentArchiveVue(ligne.getObject("id", UUID.class), ligne.getString("famille"), ligne.getString("categorie"),
                ligne.getObject("source_id", UUID.class), ligne.getObject("reference_le", OffsetDateTime.class).toInstant(),
                ligne.getObject("archive_le", OffsetDateTime.class).toInstant());
    }
}
