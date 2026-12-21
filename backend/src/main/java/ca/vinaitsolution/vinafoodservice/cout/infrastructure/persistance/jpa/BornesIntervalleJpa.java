package ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code cout.bornes_intervalle} (ADR 0009) : une ligne par type de plat borné du tenant, écrite par insertion puis par
 * mise à jour conditionnelle sur la version lue (ADR 0040).
 */
@Entity
@Table(schema = "cout", name = "bornes_intervalle")
@IdClass(BornesIntervalleJpa.Cle.class)
public class BornesIntervalleJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "type_plat_id")
    private UUID typePlatId;

    @Column(name = "borne_basse", nullable = false)
    private BigDecimal borneBasse;

    @Column(name = "borne_haute", nullable = false)
    private BigDecimal borneHaute;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID typePlatId) implements Serializable {
    }

    /** Bornes basse et haute du coût par portion. */
    public record Bornes(BigDecimal basse, BigDecimal haute) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    protected BornesIntervalleJpa() {
    }

    public BornesIntervalleJpa(Cle cle, Bornes bornes, Revision revision) {
        this.locataireId = cle.locataireId();
        this.typePlatId = cle.typePlatId();
        this.borneBasse = bornes.basse();
        this.borneHaute = bornes.haute();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID typePlatId() {
        return typePlatId;
    }

    public BigDecimal borneBasse() {
        return borneBasse;
    }

    public BigDecimal borneHaute() {
        return borneHaute;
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
