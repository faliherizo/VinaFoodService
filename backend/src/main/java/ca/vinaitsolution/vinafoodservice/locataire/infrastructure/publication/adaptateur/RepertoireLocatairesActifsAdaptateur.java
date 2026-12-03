package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Tenants actifs pour les traitements planifiés (MT-08), lus dans la portée plateforme (ADR 0011). */
@Component
public class RepertoireLocatairesActifsAdaptateur implements RepertoireLocatairesActifs {

    private final JdbcClient jdbc;
    private final PorteePlateforme portee;

    public RepertoireLocatairesActifsAdaptateur(JdbcClient jdbc, PorteePlateforme portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<String> actifs(Pagination pagination) {
        portee.appliquer();
        List<String> actifs = jdbc.sql(LocataireSql.ACTIFS).param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query(String.class).list();
        long total = jdbc.sql(LocataireSql.NOMBRE_ACTIFS).query(Long.class).single();
        return new Page<>(actifs, pagination.page(), pagination.taille(), total);
    }
}
