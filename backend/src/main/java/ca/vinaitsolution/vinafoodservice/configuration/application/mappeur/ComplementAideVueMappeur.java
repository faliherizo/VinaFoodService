package ca.vinaitsolution.vinafoodservice.configuration.application.mappeur;

import ca.vinaitsolution.vinafoodservice.configuration.application.vue.BlocAideVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ComplementAideVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.BlocAide;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Complément d'aide ⇄ vues (MT-11). */
public final class ComplementAideVueMappeur {


    private ComplementAideVueMappeur() {
    }

    public static ComplementAideVue vue(ComplementAide complement) {
        return new ComplementAideVue(complement.cle().valeur(), complement.blocs().entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey, entree -> entree.getValue().stream().map(ComplementAideVueMappeur::bloc).toList())));
    }

    public static BlocAideVue bloc(BlocAide bloc) {
        return switch (bloc) {
            case BlocAide.Paragraphe paragraphe -> new BlocAideVue(paragraphe.type(), Optional.of(paragraphe.texte()), Optional.empty(), Optional.empty());
            case BlocAide.Lien lien -> new BlocAideVue(lien.type(), Optional.empty(), Optional.of(lien.libelle()), Optional.of(lien.adresse()));
        };
    }
}
