package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code inventaire.parametres} (ADR 0009) : une ligne par tenant, écrite par insertion puis mise à jour conditionnelle
 * sur la version lue (ADR 0040) ; lue seulement par JPA.
 */
@Entity
@Table(schema = "inventaire", name = "parametres")
public class ParametresInventaireJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "seuil_ecart", nullable = false)
    private int seuilEcart;

    @Column(name = "comptage_aveugle", nullable = false)
    private boolean comptageAveugle;

    @Column(name = "delai_echeance", nullable = false)
    private int delaiEcheance;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected ParametresInventaireJpa() {
    }

    public int seuilEcart() {
        return seuilEcart;
    }

    public boolean comptageAveugle() {
        return comptageAveugle;
    }

    public int delaiEcheance() {
        return delaiEcheance;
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
