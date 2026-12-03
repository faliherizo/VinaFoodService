package ca.vinaitsolution.vinafoodservice.configuration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.FormulairePublieVue;

import java.util.List;
import java.util.Optional;

/** Port publié aux autres modules (MT-06 b) : versions publiées des formulaires du tenant (identifiant en UUID textuel). */
public interface RepertoireFormulaires {

    /** Dernière version publiée ; vide si le formulaire est inconnu du tenant ou jamais publié. */
    Optional<FormulairePublieVue> publie(LocataireId locataire, String formulaireId);

    /** Version publiée donnée (lecture d'un événement saisi avec elle). */
    Optional<FormulairePublieVue> version(LocataireId locataire, String formulaireId, int version);

    @ReferentielBorne
    List<FormulairePublieVue> publies(LocataireId locataire);
}
