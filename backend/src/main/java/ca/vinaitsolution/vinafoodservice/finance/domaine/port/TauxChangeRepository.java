package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;

import java.time.LocalDate;
import java.util.List;

/** Référentiel des taux de change du tenant (ADR 0172), en ajout seul. */
public interface TauxChangeRepository {

    void ajouter(TauxChange taux);

    /**
     * Taux de cette devise dont la date d'effet est la plus récente sans dépasser le jour : tous ceux de cette date (le dernier ajouté
     * fait foi, {@link TauxChange#enVigueur}) ; vide si aucun.
     */
    List<TauxChange> candidats(LocataireId locataire, Devise devise, LocalDate jour);
}
