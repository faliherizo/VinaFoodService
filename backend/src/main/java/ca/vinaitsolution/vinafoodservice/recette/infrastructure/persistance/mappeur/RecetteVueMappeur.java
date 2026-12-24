package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Entités JPA → vues du bottin ; la version affichée d'une recette est l'active, sinon le brouillon. */
public final class RecetteVueMappeur {

    private RecetteVueMappeur() {
    }

    public static RecetteResumeVue resume(RecetteJpa recette, List<VersionRecetteJpa> versions) {
        List<VersionRecette> lues = versions.stream().map(RecettePersistanceMappeur::version)
                .sorted(Comparator.comparingInt(VersionRecette::numero)).toList();
        Optional<VersionRecette> active = lues.stream().filter(VersionRecette::estActive).findFirst();
        Optional<VersionRecette> brouillon = lues.stream().filter(VersionRecette::estBrouillon).findFirst();
        VersionRecette affichee = active.or(() -> brouillon).orElse(lues.getLast());
        return new RecetteResumeVue(identification(recette), numeros(active, brouillon),
                affichee.contenu().portionnement().portionsBase().valeur(), affichee.contenu().estGabarit(),
                affichee.contenu().ingredients().stream().map(ingredient -> ingredient.denree().valeur()).distinct().toList(), List.of());
    }

    public static RecetteVue recette(RecetteJpa recette, List<VersionRecetteJpa> versions) {
        List<VersionRecette> lues = versions.stream().map(RecettePersistanceMappeur::version)
                .sorted(Comparator.comparingInt(VersionRecette::numero)).toList();
        return new RecetteVue(identification(recette), numeros(lues.stream().filter(VersionRecette::estActive).findFirst(),
                lues.stream().filter(VersionRecette::estBrouillon).findFirst()), recette.suivi().version(),
                lues.stream().map(RecetteVueMappeur::resume).toList());
    }

    public static VersionLueVue version(VersionRecetteJpa ligne) {
        VersionRecette version = RecettePersistanceMappeur.version(ligne);
        return new VersionLueVue(resume(version), version.contenu());
    }

    private static VersionResumeVue resume(VersionRecette version) {
        return new VersionResumeVue(version.numero(), version.etat(), version.jalons());
    }

    private static RecetteResumeVue.Identification identification(RecetteJpa recette) {
        return new RecetteResumeVue.Identification(recette.cle().id(), recette.fiche().nom(), recette.fiche().typePlatId());
    }

    private static RecetteResumeVue.Versions numeros(Optional<VersionRecette> active, Optional<VersionRecette> brouillon) {
        return new RecetteResumeVue.Versions(active.map(VersionRecette::numero), brouillon.map(VersionRecette::numero));
    }
}
