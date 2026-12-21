package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Registre des tenants (ADR 0011). L'entité ne sert qu'à inscrire : les lectures projettent les seules colonnes utiles, et chaque
 * modification est une mise à jour HQL qui ne cite que les siennes. Une entité modifiée en session réécrirait toute la ligne, donc le
 * réglage qu'un autre opérateur vient d'y porter. À l'inscription, les autres colonnes prennent la valeur par défaut de la base.
 */
@Entity
@Table(schema = "locataire", name = "locataire")
public class LocataireJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID id;

    @Embedded
    private ProfilLocataireJpa profil;

    @Column(name = "administrateur_initial", nullable = false, updatable = false)
    private String administrateurInitial;

    @Column(name = "motif_suspension")
    private String motifSuspension;

    @Column(name = "offre_id", insertable = false)
    private UUID offreId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "modules_inactifs", nullable = false, insertable = false)
    private String[] modulesInactifs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(insertable = false)
    private String destruction;

    @Embedded
    private FournisseurLocataireJpa fournisseur;

    @Column(name = "modifie_le", nullable = false, insertable = false)
    private Instant modifieLe;

    protected LocataireJpa() {
    }

    public LocataireJpa(UUID id, ProfilLocataireJpa profil, String administrateurInitial, String motifSuspension) {
        this.id = id;
        this.profil = profil;
        this.administrateurInitial = administrateurInitial;
        this.motifSuspension = motifSuspension;
    }
}
