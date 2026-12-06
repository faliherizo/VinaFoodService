package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Optional;
import java.util.UUID;

/** Entité JPA de {@code integration.erreur_ligne_lot} : une erreur d'une ligne, par rang ; remplacées à chaque application. */
@Entity
@Table(schema = "integration", name = "erreur_ligne_lot")
@IdClass(ErreurLigneLotJpa.Cle.class)
public class ErreurLigneLotJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "lot_id")
    private UUID lotId;

    @Id
    private int numero;

    @Id
    private int rang;

    @Column(updatable = false)
    private String colonne;

    @Column(nullable = false, updatable = false)
    private String code;

    /** Clé composée : tenant, lot, numéro de ligne et rang de l'erreur. */
    public record Cle(UUID locataireId, UUID lotId, int numero, int rang) implements Serializable {
    }

    protected ErreurLigneLotJpa() {
    }

    public ErreurLigneLotJpa(Cle cle, Optional<String> colonne, String code) {
        this.locataireId = cle.locataireId();
        this.lotId = cle.lotId();
        this.numero = cle.numero();
        this.rang = cle.rang();
        this.colonne = colonne.orElse(null);
        this.code = code;
    }

    public int numero() {
        return numero;
    }

    public Optional<String> colonne() {
        return Optional.ofNullable(colonne);
    }

    public String code() {
        return code;
    }
}
