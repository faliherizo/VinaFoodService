package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code traiteur.etape} (ADR 0009) : journal d'une demande, en ajout seul. */
@Entity
@Table(schema = "traiteur", name = "etape")
@IdClass(EtapeDemandeJpa.Cle.class)
public class EtapeDemandeJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID demandeId;

    private int rang;

    private String etat;

    private String par;

    private Instant le;

    private String message;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected EtapeDemandeJpa() {
    }

    /** État atteint, sujet de la personne, instant et message. */
    public record Contenu(int rang, String etat, String par, Instant le, String message) {
    }

    public EtapeDemandeJpa(Cle cle, UUID demandeId, Contenu contenu) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.demandeId = demandeId;
        this.rang = contenu.rang();
        this.etat = contenu.etat();
        this.par = contenu.par();
        this.le = contenu.le();
        this.message = contenu.message();
    }

    public Contenu contenu() {
        return new Contenu(rang, etat, par, le, message);
    }
}
