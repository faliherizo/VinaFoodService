package ca.vinaitsolution.vinafoodservice.cout.domaine.politique;

import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;

import java.util.List;
import java.util.Optional;

/** Stratégie qui choisit, parmi les offres d'une denrée au site, celle qui chiffre la ligne (EF-10, ADR 0116). */
public interface PolitiqueOffreRetenue {

    /** Vide si aucune offre. */
    Optional<Offre> retenir(List<Offre> offres);
}
