package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.critere.CriteresRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.port.RecetteLecture;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionLueVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Doublure du port de lecture des recettes, lue dans la doublure d'écriture ; mêmes garanties que l'adaptateur (contrat). */
public final class RecetteLectureMemoire implements RecetteLecture {

    private final RecetteRepositoryMemoire recettes;

    public RecetteLectureMemoire(RecetteRepositoryMemoire recettes) {
        this.recettes = recettes;
    }

    @Override
    public Page<RecetteResumeVue> recettes(LocataireId locataire, CriteresRecettes criteres, Pagination pagination) {
        List<RecetteResumeVue> retenues = recettes.toutes().stream().filter(recette -> recette.locataire().equals(locataire))
                .filter(recette -> retenue(recette, criteres))
                .sorted(Comparator.comparing((Recette recette) -> recette.fiche().nom().normalise())
                        .thenComparing(recette -> recette.id().valeur()))
                .map(RecetteLectureMemoire::resume).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenues.size());
    }

    @Override
    public Optional<RecetteVue> recette(LocataireId locataire, RecetteId recette) {
        return recettes.charger(locataire, recette).map(trouvee -> new RecetteVue(identification(trouvee), numeros(trouvee),
                trouvee.revision().version().numero(), trouvee.versions().stream().map(RecetteLectureMemoire::resume).toList()));
    }

    @Override
    public Optional<VersionLueVue> version(LocataireId locataire, RecetteId recette, int numero) {
        return recettes.charger(locataire, recette).flatMap(trouvee -> trouvee.version(numero))
                .map(version -> new VersionLueVue(resume(version), version.contenu()));
    }

    private static boolean retenue(Recette recette, CriteresRecettes criteres) {
        Set<UUID> exclues = criteres.denreesExclues().orElse(Set.of());
        return criteres.recherche().map(texte -> recette.fiche().nom().normalise().contains(normaliser(texte))).orElse(true)
                && criteres.typePlat().map(type -> recette.fiche().typePlat().valeur().equals(type)).orElse(true)
                && criteres.etat().map(etat -> recette.etat() == etat).orElse(true)
                && affichee(recette).contenu().ingredients().stream().noneMatch(ingredient -> exclues.contains(ingredient.denree().valeur()));
    }

    private static String normaliser(String texte) {
        return Normalizer.normalize(texte.strip(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static VersionRecette affichee(Recette recette) {
        return recette.versionActive().or(recette::brouillon).orElse(recette.versions().getLast());
    }

    private static RecetteResumeVue resume(Recette recette) {
        VersionRecette affichee = affichee(recette);
        return new RecetteResumeVue(identification(recette), numeros(recette), affichee.contenu().portionnement().portionsBase().valeur(),
                affichee.contenu().ingredients().stream().map(ingredient -> ingredient.denree().valeur()).distinct().toList(), List.of());
    }

    private static RecetteResumeVue.Identification identification(Recette recette) {
        return new RecetteResumeVue.Identification(recette.id().valeur(), recette.fiche().nom().valeur(),
                recette.fiche().typePlat().valeur());
    }

    private static RecetteResumeVue.Versions numeros(Recette recette) {
        return new RecetteResumeVue.Versions(recette.versionActive().map(VersionRecette::numero),
                recette.brouillon().map(VersionRecette::numero));
    }

    private static VersionResumeVue resume(VersionRecette version) {
        return new VersionResumeVue(version.numero(), version.etat(), version.jalons());
    }
}
