package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.LocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.LocataireVue;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.LocataireLigneMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class LocataireLectureAdaptateur implements LocataireLecture {

    private final JdbcClient jdbc;
    private final PorteePlateforme portee;

    public LocataireLectureAdaptateur(JdbcClient jdbc, PorteePlateforme portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LocataireVue> lister(Pagination pagination) {
        portee.appliquer();
        List<LocataireVue> elements = jdbc.sql(LocataireSql.LISTE).param("limite", pagination.taille())
                .param("decalage", pagination.decalage())
                .query((ligne, rang) -> LocataireLigneMappeur.vue(ligne)).list();
        long total = jdbc.sql(LocataireSql.NOMBRE).query(Long.class).single();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LocataireVue> parIdentifiant(LocataireId id) {
        portee.appliquer();
        return jdbc.sql(LocataireSql.PAR_IDENTIFIANT).param("id", id.valeur())
                .query((ligne, rang) -> LocataireLigneMappeur.vue(ligne)).optional();
    }
}
