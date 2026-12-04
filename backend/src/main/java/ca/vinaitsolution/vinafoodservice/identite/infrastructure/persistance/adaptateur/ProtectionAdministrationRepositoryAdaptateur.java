package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.ProvisionnementSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Protection de l'administration du tenant (ENF-10) : une ligne par tenant, remplacée par {@code INSERT … ON CONFLICT}. */
@Repository
public class ProtectionAdministrationRepositoryAdaptateur implements ProtectionAdministrationRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ProtectionAdministrationRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProtectionAdministration> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(ProvisionnementSql.PROTECTION_CHARGER).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new ProtectionAdministration(locataire, ligne.getBoolean("second_facteur_exige"),
                        new PreuveSecondFacteur(ligne.getString("preuve")))).optional();
    }

    @Override
    @Transactional
    public void enregistrer(ProtectionAdministration protection) {
        portee.appliquer(protection.locataire());
        jdbc.sql(ProvisionnementSql.PROTECTION_ENREGISTRER).param("locataire", protection.locataire().valeur())
                .param("exige", protection.secondFacteurExige()).param("preuve", protection.preuve().valeur()).update();
    }
}
