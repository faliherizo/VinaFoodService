package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code traiteur.etape} (ADR 0009) : journal d'une demande, en ajout seul. */
@Entity
@Table(schema = "traiteur", name = "etape")
public class EtapeDemandeJpa {

    @Id
    private UUID id;

    private UUID locataireId;

    private UUID demandeId;

    private int rang;

    private String etat;

    private String par;

    private Instant le;

    private String message;

    protected EtapeDemandeJpa() {
    }

    /** État atteint, sujet de la personne, instant et message. */
    public record Contenu(int rang, String etat, String par, Instant le, String message) {
    }

    public Contenu contenu() {
        return new Contenu(rang, etat, par, le, message);
    }
}
