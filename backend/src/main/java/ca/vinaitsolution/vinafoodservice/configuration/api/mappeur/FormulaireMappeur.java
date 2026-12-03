package ca.vinaitsolution.vinafoodservice.configuration.api.mappeur;

import ca.vinaitsolution.vinafoodservice.configuration.api.dto.ChampDemande;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.ChampReponse;
import ca.vinaitsolution.vinafoodservice.configuration.api.dto.FormulaireReponse;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ChampVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.FormulaireVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SaisieChampVue;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** DTO des formulaires ⇄ vues ; champs absents : saisie vide, refusée par champ. */
public final class FormulaireMappeur {

    private FormulaireMappeur() {
    }

    public static List<SaisieChampVue> champs(List<ChampDemande> demandes) {
        return Objects.requireNonNullElse(demandes, List.<ChampDemande>of()).stream().map(demande -> Objects.requireNonNullElse(demande,
                new ChampDemande(null, null, null, null, null, null, null, null))).map(demande -> new SaisieChampVue(
                Optional.ofNullable(demande.code()), Objects.requireNonNullElse(demande.libelles(), Map.of()), Optional.ofNullable(demande.type()),
                Boolean.TRUE.equals(demande.estObligatoire()), Optional.ofNullable(demande.longueurMaximale()),
                Optional.ofNullable(demande.minimum()), Optional.ofNullable(demande.maximum()), Optional.ofNullable(demande.catalogueId())))
                .toList();
    }

    public static ChampReponse champ(ChampVue vue) {
        return new ChampReponse(vue.code(), vue.libelles(), vue.type(), vue.estObligatoire(), vue.longueurMaximale().orElse(null),
                vue.minimum().orElse(null), vue.maximum().orElse(null), vue.catalogue().orElse(null));
    }

    public static FormulaireReponse formulaire(FormulaireVue vue) {
        return new FormulaireReponse(vue.id(), vue.code(), vue.libelles(), vue.versions().stream().map(version -> new FormulaireReponse.VersionReponse(
                version.numero(), version.champs().stream().map(FormulaireMappeur::champ).toList(), version.redigePar(),
                version.publiePar().orElse(null))).toList());
    }
}
