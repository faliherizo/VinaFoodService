package ca.vinaitsolution.vinafoodservice.referentiel.application.validator;

import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;

import java.time.LocalDate;

/** Demande de correspondance dont les champs sont valides, le catalogue et la cible trouvés dans le tenant. */
public record CorrespondanceValidee(ValeurCatalogue cible, Correspondance.Origine origine, LocalDate effetDu) {
}
