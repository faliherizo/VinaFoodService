package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;

import java.util.List;
import java.util.Optional;

/** Article retenu pour commander une denrée parmi les offres du fournisseur ; vide s'il n'en a aucune. */
public interface PolitiqueOffreRetenue {

    Optional<OffreFournisseur> retenir(List<OffreFournisseur> offres);
}
