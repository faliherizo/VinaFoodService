package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Code public d'un tenant (connexion locale, VM-02). Le code désigne le tenant avant que celui-ci soit connu : lecture en portée
 * plateforme, limitée à l'identifiant d'un tenant actif ; la lecture inverse se fait dans la portée du tenant lui-même.
 */
@Component
public class CodesLocatairesAdaptateur implements CodesLocataires {

    private final JdbcClient jdbc;
    private final PorteePlateforme plateforme;
    private final PorteeLocataire locataire;

    public CodesLocatairesAdaptateur(JdbcClient jdbc, PorteePlateforme plateforme, PorteeLocataire locataire) {
        this.jdbc = jdbc;
        this.plateforme = plateforme;
        this.locataire = locataire;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LocataireId> actifParCode(String code) {
        plateforme.appliquer();
        return jdbc.sql(LocataireSql.ACTIF_PAR_CODE).param("code", code).query(UUID.class).optional().map(LocataireId::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> codeDe(LocataireId tenant) {
        locataire.appliquer(tenant);
        return jdbc.sql(LocataireSql.CODE).param("id", tenant.valeur()).query(String.class).optional();
    }
}
