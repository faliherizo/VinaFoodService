package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresConnexionLocale;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code identite.parametres_connexion_locale} : une ligne par tenant (ADR 0009, ADR 0039). */
@Entity
@Table(schema = "identite", name = "parametres_connexion_locale")
public class ParametresConnexionLocaleJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;
    @Column(name = "est_active", nullable = false)
    private boolean estActive;
    @Column(name = "essais_maximum", nullable = false)
    private int essaisMaximum;
    @Column(name = "verrouillage_minutes", nullable = false)
    private int verrouillageMinutes;
    @Column(name = "validite_lien_minutes", nullable = false)
    private int validiteLienMinutes;
    @Column(name = "longueur_minimale", nullable = false)
    private int longueurMinimale;

    protected ParametresConnexionLocaleJpa() {
    }

    public ParametresConnexionLocaleJpa(ParametresConnexionLocale parametres) {
        this.locataireId = parametres.locataire().valeur();
        this.estActive = parametres.estActive();
        this.essaisMaximum = parametres.essaisMaximum();
        this.verrouillageMinutes = parametres.verrouillageMinutes();
        this.validiteLienMinutes = parametres.validiteLienMinutes();
        this.longueurMinimale = parametres.longueurMinimale();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public boolean estActive() {
        return estActive;
    }

    public int essaisMaximum() {
        return essaisMaximum;
    }

    public int verrouillageMinutes() {
        return verrouillageMinutes;
    }

    public int validiteLienMinutes() {
        return validiteLienMinutes;
    }

    public int longueurMinimale() {
        return longueurMinimale;
    }
}
