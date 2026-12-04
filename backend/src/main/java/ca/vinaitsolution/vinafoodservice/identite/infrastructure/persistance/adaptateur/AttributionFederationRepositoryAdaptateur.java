package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.ProvisionnementSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Attributions de source {@code federation} (ADR 0111) ; les attributions manuelles et d'annuaire restent. */
@Repository
public class AttributionFederationRepositoryAdaptateur implements AttributionFederationRepository {

    private final JdbcClient jdbc;
    private final GenerateurIdentifiant identifiants;
    private final PorteeLocataire portee;

    public AttributionFederationRepositoryAdaptateur(JdbcClient jdbc, GenerateurIdentifiant identifiants, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.identifiants = identifiants;
        this.portee = portee;
    }

    @Override
    @Transactional
    public Set<RoleId> remplacer(LocataireId locataire, UtilisateurId utilisateur, Set<RoleId> roles) {
        portee.appliquer(locataire);
        Set<UUID> attendus = roles.stream().map(RoleId::valeur).collect(Collectors.toSet());
        Set<UUID> retires = jdbc.sql(ProvisionnementSql.ATTRIBUTIONS_FEDERATION).param("locataire", locataire.valeur())
                .param("utilisateur", utilisateur.valeur()).query(UUID.class).list().stream()
                .filter(role -> !attendus.contains(role)).collect(Collectors.toSet());
        retires.forEach(role -> jdbc.sql(ProvisionnementSql.ATTRIBUTION_RETIRER).param("locataire", locataire.valeur())
                .param("utilisateur", utilisateur.valeur()).param("role", role).update());
        attendus.forEach(role -> jdbc.sql(ProvisionnementSql.ATTRIBUTION_AJOUTER).param("locataire", locataire.valeur())
                .param("id", identifiants.nouveau()).param("utilisateur", utilisateur.valeur()).param("role", role).update());
        return retires.stream().map(RoleId::new).collect(Collectors.toUnmodifiableSet());
    }
}
