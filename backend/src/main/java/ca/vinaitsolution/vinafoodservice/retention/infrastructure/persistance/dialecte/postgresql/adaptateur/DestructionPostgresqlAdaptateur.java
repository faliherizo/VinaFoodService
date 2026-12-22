package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Destruction;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Destruction par la seule fonction {@code retention.purger} (ADR 0015) : le rôle applicatif n'a aucun DELETE. Propre à PostgreSQL
 * (ADR 0189, lot 5) : la fonction supprime avec les droits de son propriétaire. {@code @Repository} garde la traduction des erreurs
 * de la base en {@code DataAccessException}.
 */
@Repository
@DialectePostgresql
public class DestructionPostgresqlAdaptateur implements Destruction {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public DestructionPostgresqlAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public int detruire(LocataireId locataire, String categorie, Instant avant, int limite) {
        portee.appliquer(locataire);
        Object detruites = entites.createNativeQuery("SELECT retention.purger(:categorie, :locataire, :avant, :limite)")
                .setParameter("categorie", categorie).setParameter("locataire", locataire.valeur())
                .setParameter("avant", OffsetDateTime.ofInstant(avant, ZoneOffset.UTC)).setParameter("limite", limite).getSingleResult();
        return ((Number) detruites).intValue();
    }
}
