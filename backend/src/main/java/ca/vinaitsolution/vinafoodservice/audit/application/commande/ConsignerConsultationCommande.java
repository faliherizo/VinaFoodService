package ca.vinaitsolution.vinafoodservice.audit.application.commande;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.NatureConsultation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

public record ConsignerConsultationCommande(LocataireId locataire, Acteur acteur, Objet objet,
                                            Optional<String> motif) {

    /** Nature et éléments consultés. */
    public record Objet(NatureConsultation nature, UUID personne, UUID element) {
    }
}
