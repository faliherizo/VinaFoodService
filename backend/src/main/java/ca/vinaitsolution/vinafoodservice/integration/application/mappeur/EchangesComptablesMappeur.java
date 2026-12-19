package ca.vinaitsolution.vinafoodservice.integration.application.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeCorrespondance;

import java.util.Arrays;
import java.util.Optional;

/** Traductions de l'application des échanges comptables (VF-27) : natures saisies et vue d'un chargement. */
public final class EchangesComptablesMappeur {

    public static final String TYPE_CHARGEMENT_INVALIDE = "integration.comptable.type-chargement-invalide";
    public static final String TYPE_CORRESPONDANCE_INVALIDE = "integration.comptable.type-correspondance-invalide";

    private EchangesComptablesMappeur() {
    }

    /** @throws ValidationEchouee sur le champ {@code type} si la saisie ne nomme aucune donnée comptable */
    public static TypeChargement typeChargement(Optional<String> saisie) {
        return saisie.flatMap(texte -> Arrays.stream(TypeChargement.values()).filter(type -> type.name().equals(texte)).findFirst())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("type", TYPE_CHARGEMENT_INVALIDE));
    }

    /** @throws ValidationEchouee sur le champ {@code type} si la saisie ne nomme aucune nature de correspondance */
    public static TypeCorrespondance typeCorrespondance(String saisie) {
        return Arrays.stream(TypeCorrespondance.values()).filter(type -> type.name().equals(saisie)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("type", TYPE_CORRESPONDANCE_INVALIDE));
    }

    public static ChargementComptableVue chargement(ChargementComptable chargement) {
        ChargementComptable.Deroulement deroulement = chargement.deroulement();
        return new ChargementComptableVue(chargement.id().valeur(), deroulement.type().name(), deroulement.declenchement().name(),
                new ChargementComptableVue.PeriodeChargementVue(deroulement.debut(), deroulement.fin(),
                        deroulement.complet()), chargement.echec(),
                new ChargementComptableVue.CompteursChargementVue(chargement.bilan().lues(), chargement.bilan().importees(),
                        chargement.bilan().dejaPresentes(), chargement.bilan().rejetees().size()));
    }
}
