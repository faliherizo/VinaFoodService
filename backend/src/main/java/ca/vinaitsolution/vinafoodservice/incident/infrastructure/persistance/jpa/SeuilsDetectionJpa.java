package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Seuils propres au tenant, en lecture : l'écriture passe par le dépôt, « insérer ou remplacer » en une instruction (aucune course entre deux définitions). */
@Entity
@Table(schema = "incident", name = "seuils_detection")
public class SeuilsDetectionJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(nullable = false)
    private int seuil;

    @Column(name = "fenetre_minutes", nullable = false)
    private int fenetreMinutes;

    protected SeuilsDetectionJpa() {
    }

    public int seuil() {
        return seuil;
    }

    public int fenetreMinutes() {
        return fenetreMinutes;
    }
}
