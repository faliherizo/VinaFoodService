package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contrôle du tenant actif à chaque requête (ADR 0011) : lu dans la portée du tenant lui-même, la RLS ne lui montre que sa
 * ligne. Inconnu = refusé (échec fermé).
 */
@Component
public class RegistreLocatairesAdaptateur implements RegistreLocataires {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public RegistreLocatairesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estActif(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(LocataireSql.EST_ACTIF).param("id", locataire.valeur()).query(Boolean.class).optional()
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
        portee.appliquer(locataire);
        return jdbc.sql(LocataireSql.EST_ADMINISTRATEUR_INITIAL).param("id", locataire.valeur()).param("sujet", sujet)
                .query(Boolean.class).optional().orElse(false);
    }
}
