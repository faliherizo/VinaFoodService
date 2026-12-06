package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Offres d'un fournisseur pour des denrées au jour (couche anticorruption vers le catalogue et la tarification) : ses articles actifs
 * qui ont un prix en vigueur ; une denrée sans offre est absente.
 */
public interface OffresFournisseur {

    Map<DenreeId, List<OffreFournisseur>> offres(LocataireId locataire, FournisseurId fournisseur, Set<DenreeId> denrees, LocalDate jour);
}
