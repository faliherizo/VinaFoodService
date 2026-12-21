package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code traiteur.parametres_imputation} (ADR 0176) : une ligne par tenant, écrite sur la version lue (ADR 0040). */
@Entity
@Table(schema = "traiteur", name = "parametres_imputation")
public class ParametresImputationJpa {

    @Id
    private UUID locataireId;

    private String categorie;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    /** Catégorie budgétaire, version, auteur et instant de la dernière écriture. */
    public record Contenu(String categorie, long version, String par, Instant le) {
    }

    protected ParametresImputationJpa() {
    }

    public ParametresImputationJpa(UUID locataireId, Contenu contenu) {
        this.locataireId = locataireId;
        this.categorie = contenu.categorie();
        this.version = contenu.version();
        this.modifiePar = contenu.par();
        this.modifieLe = contenu.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Contenu contenu() {
        return new Contenu(categorie, version, modifiePar, modifieLe);
    }
}
