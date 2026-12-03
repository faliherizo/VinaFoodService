package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.ModulesInactifs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.ListeModulesMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Modules désactivés du tenant, lus à chaque requête dans la portée du tenant lui-même (la RLS ne lui montre que sa ligne), comme
 * son statut actif (ADR 0019). Tenant inconnu : aucun module désactivé (son jeton est déjà refusé par le contrôle du tenant actif).
 */
@Component
public class ModulesInactifsAdaptateur implements ModulesInactifs {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ModulesInactifsAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> modulesInactifs(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(LocataireSql.MODULES_INACTIFS).param("id", locataire.valeur()).query(String.class).optional()
                .map(ListeModulesMappeur::codes)
                .orElse(Set.of());
    }
}
