package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.parametres_annuaire} (ADR 0045), lue ici ; écrite sur la version lue par requête native. */
@Entity
@Table(schema = "identite", name = "parametres_annuaire")
public class ParametresAnnuaireJpa {

    @Id
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "est_actif", nullable = false)
    private boolean estActif;
    @Column(name = "url")
    private String url;
    @Column(name = "base_recherche")
    private String baseRecherche;
    @Column(name = "attribut_identifiant")
    private String attributIdentifiant;
    @Column(name = "base_groupes")
    private String baseGroupes;
    @Column(name = "compte_service")
    private String compteService;
    @Column(name = "certificat_autorite")
    private String certificatAutorite;
    @Column(name = "version", nullable = false)
    private int version;
    @Column(name = "modifie_par")
    private String modifiePar;
    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected ParametresAnnuaireJpa() {
    }

    public UUID locataireId() {
        return locataireId;
    }

    public boolean estActif() {
        return estActif;
    }

    public String url() {
        return url;
    }

    public String baseRecherche() {
        return baseRecherche;
    }

    public String attributIdentifiant() {
        return attributIdentifiant;
    }

    public String baseGroupes() {
        return baseGroupes;
    }

    public String compteService() {
        return compteService;
    }

    public String certificatAutorite() {
        return certificatAutorite;
    }

    public int version() {
        return version;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
