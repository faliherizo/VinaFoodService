package ca.vinaitsolution.vinafoodservice.configuration.api.mappeur;

import ca.vinaitsolution.vinafoodservice.configuration.api.dto.BlocAideReponse;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.ComplementAideReponse;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.BlocAideVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ComplementAideVue;

import java.util.Map;
import java.util.stream.Collectors;

/** Vues des compléments d'aide ⇄ DTO de l'API (MT-11) : champs absents d'un bloc rendus nuls. */
public final class ComplementAideMappeur {

    private ComplementAideMappeur() {
    }

    public static ComplementAideReponse reponse(ComplementAideVue vue) {
        return new ComplementAideReponse(vue.cle(), vue.blocs().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                entree -> entree.getValue().stream().map(ComplementAideMappeur::bloc).toList())));
    }

    private static BlocAideReponse bloc(BlocAideVue vue) {
        return new BlocAideReponse(vue.type(), vue.texte().orElse(null), vue.libelle().orElse(null), vue.adresse().orElse(null));
    }
}
