package ca.vinaitsolution.vinafoodservice.finance.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Prévisionnel et réel des six semaines qui finissent à la semaine demandée (par défaut la courante), d'un site ou de la portée. */
public record PrevisionnelHebdomadaireRequete(LocataireId locataire, Optional<String> semaine, Optional<UUID> site) {
}
