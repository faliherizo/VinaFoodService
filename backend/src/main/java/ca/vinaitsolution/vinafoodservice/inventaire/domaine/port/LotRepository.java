package ca.vinaitsolution.vinafoodservice.inventaire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Lots et imputations, en ajout seul (ADR 0132) : un lot ne se modifie pas, sa quantité restante est la somme de ses imputations. */
public interface LotRepository {

    void ajouter(Lot lot);

    /** @throws IllegalArgumentException si une imputation vise un lot inconnu du tenant */
    void imputer(ImputationsLots imputations);

    /** Lot du tenant ; vide s'il est inconnu ou d'un autre tenant. */
    Optional<Lot> lot(LocataireId locataire, LotId lot);

    /** Quantité restante du lot ; 0 s'il est inconnu. */
    BigDecimal restant(LocataireId locataire, LotId lot);

    /** Lots de la denrée au site dont la quantité restante est positive (au plus quelques dizaines). */
    List<SoldeLot> soldes(LocataireId locataire, SiteId site, DenreeId denree);
}
