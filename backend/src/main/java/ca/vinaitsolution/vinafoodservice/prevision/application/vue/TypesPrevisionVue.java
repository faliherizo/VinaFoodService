package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.util.List;

/** Types désignés par le tenant pour la prévision ; une liste vide pour un rôle sans catalogue désigné (VF-16). */
public record TypesPrevisionVue(List<TypePrevisionVue> repas, List<TypePrevisionVue> travaux, List<TypePrevisionVue> evenements) {

    public TypesPrevisionVue {
        repas = List.copyOf(repas);
        travaux = List.copyOf(travaux);
        evenements = List.copyOf(evenements);
    }
}
