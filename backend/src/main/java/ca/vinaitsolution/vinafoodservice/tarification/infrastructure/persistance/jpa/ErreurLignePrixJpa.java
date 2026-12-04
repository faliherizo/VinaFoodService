package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Optional;
import java.util.UUID;

/** Entité JPA de {@code tarification.erreur_ligne_prix} : une erreur d'une ligne, par rang ; en ajout seul. */
@Entity
@Table(schema = "tarification", name = "erreur_ligne_prix")
@IdClass(ErreurLignePrixJpa.Cle.class)
public class ErreurLignePrixJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "liste_id")
    private UUID listeId;

    @Id
    private int numero;

    @Id
    private int rang;

    @Column(updatable = false)
    private String colonne;

    @Column(nullable = false, updatable = false)
    private String code;

    /** Clé composée : tenant, liste, numéro de ligne et rang de l'erreur. */
    public record Cle(UUID locataireId, UUID listeId, int numero, int rang) implements Serializable {
    }

    protected ErreurLignePrixJpa() {
    }

    public ErreurLignePrixJpa(Cle cle, Optional<String> colonne, String code) {
        this.locataireId = cle.locataireId();
        this.listeId = cle.listeId();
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
