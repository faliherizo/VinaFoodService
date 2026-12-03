package ca.vinaitsolution.vinafoodservice.configuration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;

import java.util.List;
import java.util.Optional;

/** Formulaires du tenant : au plus {@value #MAXIMUM} (référentiel borné), uniques par code. */
public interface FormulaireRepository {

    int MAXIMUM = 200;

    /** Un code pris lève {@code CodeFormulaireDejaUtilise}, même en course. */
    void ajouter(Formulaire formulaire);

    Optional<Formulaire> charger(LocataireId locataire, FormulaireId formulaire);

    void mettreAJour(Formulaire formulaire);

    /** Formulaires du tenant par code, au plus {@link #MAXIMUM}. */
    List<Formulaire> lister(LocataireId locataire);
}
