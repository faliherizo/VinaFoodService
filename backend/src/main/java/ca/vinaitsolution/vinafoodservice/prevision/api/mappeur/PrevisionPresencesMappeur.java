package ca.vinaitsolution.vinafoodservice.prevision.api.mappeur;

import ca.vinaitsolution.vinafoodservice.prevision.api.dto.FacteurReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.ParametresPrevisionReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.PrevisionPresencesReponse;
import ca.vinaitsolution.vinafoodservice.prevision.api.dto.TypesPrevisionReponse;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.FacteurVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresPrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypesPrevisionVue;

import java.util.List;
import java.util.OptionalInt;

/** Vues ⇄ réponses de la prévision des présences (VF-16). */
public final class PrevisionPresencesMappeur {

    private PrevisionPresencesMappeur() {
    }

    public static PrevisionPresencesReponse prevision(PrevisionPresencesVue vue) {
        return new PrevisionPresencesReponse(vue.strategie(), vue.version(), vue.typesRepasDesignes(),
                vue.lignes().stream().map(PrevisionPresencesMappeur::ligne).toList());
    }

    private static PrevisionPresencesReponse.Ligne ligne(PrevisionPresencesVue.Ligne ligne) {
        PrevisionPresencesVue.Prevision prevision = ligne.prevision();
        return new PrevisionPresencesReponse.Ligne(ligne.jour(), ligne.typeRepasId(), ligne.prevu(), prevision.valeur(),
                prevision.minimum(), prevision.maximum(), entier(ligne.constat().reel()), entier(ligne.constat().ecart()),
                prevision.strategie(), prevision.repli(), prevision.facteurs().stream().map(PrevisionPresencesMappeur::facteur).toList());
    }

    private static PrevisionPresencesReponse.Facteur facteur(PrevisionPresencesVue.Facteur facteur) {
        return new PrevisionPresencesReponse.Facteur(facteur.source(), facteur.typeId().orElse(null), facteur.detail(),
                facteur.valeur(), facteur.effet());
    }

    private static Integer entier(OptionalInt valeur) {
        return valeur.isPresent() ? valeur.getAsInt() : null;
    }

    public static FacteurReponse facteur(FacteurVue vue) {
        return new FacteurReponse(vue.id(), vue.siteId(), vue.nature(), vue.typeId(), vue.periode().du(), vue.periode().au(),
                vue.effetPourcentage(), vue.description());
    }

    public static ParametresPrevisionReponse parametres(ParametresPrevisionVue vue) {
        return new ParametresPrevisionReponse(vue.strategie(), vue.fenetreJours(), vue.minimumObservations(), vue.version());
    }

    public static TypesPrevisionReponse types(TypesPrevisionVue vue) {
        return new TypesPrevisionReponse(types(vue.repas()), types(vue.travaux()), types(vue.evenements()));
    }

    private static List<TypesPrevisionReponse.Type> types(List<TypePrevisionVue> types) {
        return types.stream().map(type -> new TypesPrevisionReponse.Type(type.id(), type.code(), type.libelles(), type.estEnVigueur()))
                .toList();
    }
}
