package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteJetonScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.ProvisionnementSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Optional;

/** Jeton SCIM du tenant (ADR 0111) : une ligne par tenant, remplacée d'un bloc par {@code INSERT … ON CONFLICT}. */
@Repository
public class JetonScimRepositoryAdaptateur implements JetonScimRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public JetonScimRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<JetonScim> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.JETON_CHARGER).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new JetonScim(locataire, new EmpreinteJetonScim(ligne.getString("empreinte")),
                        ligne.getTimestamp("emis_le").toInstant())).optional();
    }

    @Override
    @Transactional
    public void remplacer(JetonScim jeton) {
        portee.appliquer(jeton.locataire());
        jdbc.sql(ProvisionnementSql.JETON_REMPLACER).param("locataire", jeton.locataire().valeur())
                .param("empreinte", jeton.empreinte().valeur()).param("emisLe", Timestamp.from(jeton.emisLe())).update();
    }

    @Override
    @Transactional
    public void retirer(LocataireId locataire) {
        portee.appliquer(locataire);
        jdbc.sql(ProvisionnementSql.JETON_RETIRER).param("locataire", locataire.valeur()).update();
    }
}
