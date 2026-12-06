package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.util.Optional;

public record ListerMetsRequete(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination) {
}
