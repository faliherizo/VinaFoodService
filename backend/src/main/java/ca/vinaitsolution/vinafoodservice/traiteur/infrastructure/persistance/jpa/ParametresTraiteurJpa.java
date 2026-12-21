package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code traiteur.parametres} (ADR 0009) : une ligne par tenant, écrite sur la version lue (ADR 0040). */
@Entity
@Table(schema = "traiteur", name = "parametres")
public class ParametresTraiteurJpa {

    @Id
    private UUID locataireId;

    private int delaiMinimalHeures;

    private boolean avisCourrielResident;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    protected ParametresTraiteurJpa() {
    }

    /** Délai, avis au résident par courriel, version, auteur et instant de la dernière écriture. */
    public record Contenu(int delaiMinimalHeures, boolean avisCourrielResident, long version, String par, Instant le) {
    }

    public ParametresTraiteurJpa(UUID locataireId, Contenu contenu) {
        this.locataireId = locataireId;
        this.delaiMinimalHeures = contenu.delaiMinimalHeures();
        this.avisCourrielResident = contenu.avisCourrielResident();
        this.version = contenu.version();
        this.modifiePar = contenu.par();
        this.modifieLe = contenu.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Contenu contenu() {
        return new Contenu(delaiMinimalHeures, avisCourrielResident, version, modifiePar, modifieLe);
    }
}
