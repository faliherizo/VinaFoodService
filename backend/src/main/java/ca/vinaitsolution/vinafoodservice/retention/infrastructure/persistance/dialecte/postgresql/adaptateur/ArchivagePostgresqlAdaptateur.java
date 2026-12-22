package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.dialecte.postgresql.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.DialectePostgresql;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Archivage;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Archivage et disposition par les seules fonctions {@code retention.archiver} et {@code retention.disposer} (ADR 0031). Propre à
 * PostgreSQL (ADR 0189, lot 5) : chaque fonction copie dans l'archive puis supprime en une instruction, avec les droits de son
 * propriétaire ; le rôle applicatif n'a aucun {@code DELETE}. HQL ne sait ni appeler une fonction qui écrit, ni prendre d'autres
 * droits. {@code @Repository} garde la traduction des erreurs de la base en {@code DataAccessException}.
 */
@Repository
@DialectePostgresql
public class ArchivagePostgresqlAdaptateur implements Archivage {

    private static final String ARCHIVER = "SELECT retention.archiver(:categorie, :locataire, :avant, :limite)";
    private static final String DISPOSER = "SELECT retention.disposer(:categorie, :locataire, :avant, :limite)";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ArchivagePostgresqlAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public int archiver(LocataireId locataire, String categorie, Instant avant, int limite) {
        return executer(ARCHIVER, new Lot(locataire, categorie, avant, limite));
    }

    @Override
    @Transactional
    public int disposer(LocataireId locataire, String categorie, Instant avant, int limite) {
        return executer(DISPOSER, new Lot(locataire, categorie, avant, limite));
    }

    /** Tenant, catégorie, date limite et taille d'un lot. */
    private record Lot(LocataireId locataire, String categorie, Instant avant, int limite) {
    }

    private int executer(String fonction, Lot lot) {
        portee.appliquer(lot.locataire());
        Object volume = entites.createNativeQuery(fonction).setParameter("categorie", lot.categorie())
                .setParameter("locataire", lot.locataire().valeur()).setParameter("avant", OffsetDateTime.ofInstant(lot.avant(), ZoneOffset.UTC))
                .setParameter("limite", lot.limite()).getSingleResult();
        return ((Number) volume).intValue();
    }
}
