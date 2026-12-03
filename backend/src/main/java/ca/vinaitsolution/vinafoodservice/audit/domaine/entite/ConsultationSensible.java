package ca.vinaitsolution.vinafoodservice.audit.domaine.entite;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Consultation;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.ConsultationSensibleId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/**
 * Entrée du journal de consultation (preuve, Contrat 10.15.04) : immuable et en ajout seul — la base n'accorde ni mise à jour
 * ni suppression au rôle applicatif.
 */
public final class ConsultationSensible {

    private final ConsultationSensibleId id;
    private final LocataireId locataire;
    private final Acteur acteur;
    private final Consultation consultation;

    public ConsultationSensible(ConsultationSensibleId id, LocataireId locataire, Acteur acteur,
                                Consultation consultation) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.acteur = Objects.requireNonNull(acteur, "acteur");
        this.consultation = Objects.requireNonNull(consultation, "consultation");
    }

    public ConsultationSensibleId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Acteur acteur() {
        return acteur;
    }

    public Consultation consultation() {
        return consultation;
    }
}
