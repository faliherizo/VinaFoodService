package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code synchronisation.operation} (ADR 0009) : clé d'idempotence d'une saisie appliquée. L'écriture est une insertion
 * conditionnelle ({@code ON CONFLICT DO NOTHING}) ; la clé primaire réelle est {@code (locataire_id, id)}, l'identifiant généré par
 * le client suffisant à JPA.
 */
@Entity
@Table(schema = "synchronisation", name = "operation")
public class OperationSynchroniseeJpa {

    @Id
    private UUID id;

    private UUID locataireId;

    private String type;

    private String auteur;

    private Instant saisieLe;

    private Instant recueLe;

    protected OperationSynchroniseeJpa() {
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String type() {
        return type;
    }

    public String auteur() {
        return auteur;
    }

    public Instant saisieLe() {
        return saisieLe;
    }

    public Instant recueLe() {
        return recueLe;
    }
}
