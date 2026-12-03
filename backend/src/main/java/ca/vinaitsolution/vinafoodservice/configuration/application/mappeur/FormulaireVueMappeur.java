package ca.vinaitsolution.vinafoodservice.configuration.application.mappeur;

import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ChampVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.FormulairePublieVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.FormulaireVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ChampFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.VersionFormulaire;

/** Formulaire du domaine → vues (administration, version publiée). */
public final class FormulaireVueMappeur {

    private FormulaireVueMappeur() {
    }

    public static ChampVue champ(ChampFormulaire champ) {
        return new ChampVue(champ.code(), champ.libelles(), champ.type().name(), champ.estObligatoire(), champ.contraintes().longueurMaximale(),
                champ.contraintes().minimum(), champ.contraintes().maximum(), champ.contraintes().catalogue());
    }

    public static FormulaireVue vue(Formulaire formulaire) {
        return new FormulaireVue(formulaire.id().valeur(), formulaire.identite().code(), formulaire.libelles(), formulaire.versions().stream()
                .map(version -> new FormulaireVue.VersionVue(version.numero(), version.champs().stream().map(FormulaireVueMappeur::champ).toList(),
                        version.redaction().acteur().sujet(), version.publication().map(signature -> signature.acteur().sujet()))).toList());
    }

    public static FormulairePublieVue publie(Formulaire formulaire, VersionFormulaire version) {
        return new FormulairePublieVue(formulaire.id().valeur(), formulaire.identite().code(), formulaire.libelles(), version.numero(),
                version.champs().stream().map(FormulaireVueMappeur::champ).toList());
    }
}
