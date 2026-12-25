package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code menu.parametres_cout} (ADR 0009, VF-89) : stratégie du coût par convive du tenant, écrite par insertion sur la
 * version 0 puis par mise à jour conditionnelle sur la version lue (ADR 0040).
 */
@Entity
@Table(schema = "menu", name = "parametres_cout")
public class ParametresCoutJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(nullable = false)
    private String strategie;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String modifiePar, Instant modifieLe) {
    }

    protected ParametresCoutJpa() {
    }

    public ParametresCoutJpa(UUID locataireId, String strategie, Revision revision) {
        this.locataireId = locataireId;
        this.strategie = strategie;
        this.version = revision.version();
        this.modifiePar = revision.modifiePar();
        this.modifieLe = revision.modifieLe();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public String strategie() {
        return strategie;
    }

    public long version() {
        return version;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
