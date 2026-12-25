package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code approvisionnement.avenant_commande} (VF-92, ADR 0206) : en ajout seul, insérée par {@code persist}. */
@Entity
@Table(schema = "approvisionnement", name = "avenant_commande")
@IdClass(AvenantCommandeJpa.Cle.class)
public class AvenantCommandeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "commande_id", nullable = false)
    private UUID commandeId;

    @Column(name = "numero", nullable = false)
    private int numero;

    @Column(name = "motif", nullable = false)
    private String motif;

    @Column(name = "emis_par", nullable = false)
    private String emisPar;

    @Column(name = "emis_le", nullable = false)
    private Instant emisLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Numéro, motif, qui et quand. */
    public record Contenu(int numero, String motif, String par, Instant le) {
    }

    protected AvenantCommandeJpa() {
    }

    public AvenantCommandeJpa(Cle cle, UUID commandeId, Contenu contenu) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.commandeId = commandeId;
        this.numero = contenu.numero();
        this.motif = contenu.motif();
        this.emisPar = contenu.par();
        this.emisLe = contenu.le();
    }

    public UUID id() {
        return id;
    }

    public UUID commandeId() {
        return commandeId;
    }

    public int numero() {
        return numero;
    }

    public String motif() {
        return motif;
    }

    public String emisPar() {
        return emisPar;
    }

    public Instant emisLe() {
        return emisLe;
    }
}
