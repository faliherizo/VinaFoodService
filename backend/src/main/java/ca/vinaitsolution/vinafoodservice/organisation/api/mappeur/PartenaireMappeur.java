package ca.vinaitsolution.vinafoodservice.organisation.api.mappeur;

import ca.vinaitsolution.vinafoodservice.organisation.api.dto.AffectationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.PartenaireReponse;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.AffectationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;

/** Vues des partenaires ⇄ réponses de l'API (un champ facultatif absent devient nul). */
public final class PartenaireMappeur {

    private PartenaireMappeur() {
    }

    public static PartenaireReponse partenaire(PartenaireVue vue) {
        return new PartenaireReponse(vue.id(), vue.code(), vue.nom(), vue.nature(), vue.numeroExterne().orElse(null));
    }

    public static AffectationReponse affectation(AffectationVue vue) {
        return new AffectationReponse(vue.id(), vue.installationId(), vue.debut(), vue.fin().orElse(null), vue.etat().name(),
                vue.estOuverte());
    }
}
