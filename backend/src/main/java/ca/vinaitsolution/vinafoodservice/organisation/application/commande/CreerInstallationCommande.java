package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;

import java.time.LocalDate;
import java.util.Optional;

/** Nouvelle installation ; sans date de début, elle est active dès aujourd'hui ; le type est facultatif (MT-04). */
public record CreerInstallationCommande(LocataireId locataire, String code, String nom, Optional<LocalDate> activeDu,
                                        Optional<TypeInstallationId> type) {
}
