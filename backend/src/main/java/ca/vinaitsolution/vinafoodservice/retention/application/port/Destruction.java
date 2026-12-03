package ca.vinaitsolution.vinafoodservice.retention.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Instant;

/** Destruction bornée d'une catégorie du tenant (ADR 0015) : lignes terminées antérieures à {@code avant}, au plus {@code limite}. */
public interface Destruction {

    int detruire(LocataireId locataire, String categorie, Instant avant, int limite);
}
