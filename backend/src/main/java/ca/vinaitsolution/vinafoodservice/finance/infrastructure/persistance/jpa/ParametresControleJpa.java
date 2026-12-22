package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.parametres_controle} (ADR 0189) : paramètres du contrôle des prix, une ligne par tenant écrite sur
 * la version lue. Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "parametres_controle")
public class ParametresControleJpa {

    @Id
    private UUID locataireId;

    private BigDecimal tolerancePourcentage;

    private BigDecimal toleranceMontant;

    private BigDecimal seuilDoubleControle;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    private String reponseDemandes;

    protected ParametresControleJpa() {
    }
}
