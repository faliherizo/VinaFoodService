package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code finance.parametres} (ADR 0009), lue seulement : une ligne par tenant. */
@Entity
@Table(schema = "finance", name = "parametres")
public class ParametresFinanceJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "seuil_approbation")
    private BigDecimal seuilApprobation;

    @Column(name = "devise_tenue", nullable = false)
    private String deviseTenue;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected ParametresFinanceJpa() {
    }

    public UUID locataireId() {
        return locataireId;
    }

    public BigDecimal seuilApprobation() {
        return seuilApprobation;
    }

    public String deviseTenue() {
        return deviseTenue;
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
