package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Profil du tableau de bord (VF-52) : nom, priorité, indicateurs en JSON (noms, dans l'ordre), version et dernier auteur. */
@Entity
@Table(schema = "configuration", name = "profil_tableau")
@IdClass(ProfilTableauJpa.Cle.class)
public class ProfilTableauJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private short priorite;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String indicateurs;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Contenu écrit : nom, priorité, indicateurs (JSON). */
    public record Contenu(String nom, int priorite, String indicateurs) {
    }

    /** Révision écrite : version, auteur (sujet) et instant. */
    public record Ecriture(long version, String modifiePar, Instant modifieLe) {
    }

    protected ProfilTableauJpa() {
    }

    public ProfilTableauJpa(Cle cle, Contenu contenu, Ecriture ecriture) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        remplacer(contenu, ecriture);
    }

    public final void remplacer(Contenu contenu, Ecriture ecriture) {
        this.nom = contenu.nom();
        this.priorite = (short) contenu.priorite();
        this.indicateurs = contenu.indicateurs();
        this.version = ecriture.version();
        this.modifiePar = ecriture.modifiePar();
        this.modifieLe = ecriture.modifieLe();
    }

    public UUID id() {
        return id;
    }

    public String nom() {
        return nom;
    }

    public int priorite() {
        return priorite;
    }

    public String indicateurs() {
        return indicateurs;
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
