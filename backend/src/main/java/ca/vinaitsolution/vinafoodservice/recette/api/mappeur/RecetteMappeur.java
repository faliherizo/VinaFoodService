package ca.vinaitsolution.vinafoodservice.recette.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.AllergenePresenceReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.AllergeneRecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.ComposanteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.DenreeProposeeReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.EchelleReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.IngredientReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.QuantiteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecetteResumeReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.ReferenceRecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.ReferencesRecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.UstensileReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.VersionRecetteReponse;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.VersionResumeReponse;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ComposanteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.IngredientEchelonneVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.RecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferenceRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.ReferencesRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionRecetteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VersionResumeVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Consigne;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Cuisson;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Duree;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.MaintienQualite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ModeCuissonId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Precision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PresenceAllergene;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Temperature;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Vues du bottin → réponses de l'API (dates en instants, numéros absents en {@code null}). */
public final class RecetteMappeur {

    private RecetteMappeur() {
    }

    public static ReferencesRecetteReponse references(ReferencesRecetteVue vue) {
        return new ReferencesRecetteReponse(references(vue.typesPlat()), references(vue.modesCuisson()), references(vue.ustensiles()),
                references(vue.unites()), references(vue.allergenes()), references(vue.categories()));
    }

    private static List<ReferenceRecetteReponse> references(List<ReferenceRecetteVue> valeurs) {
        return valeurs.stream().map(valeur -> new ReferenceRecetteReponse(valeur.id(), valeur.code(), valeur.libelles(),
                valeur.estEnVigueur())).toList();
    }

    public static List<DenreeProposeeReponse> denrees(List<DenreeIngredientVue> denrees) {
        return denrees.stream().map(denree -> new DenreeProposeeReponse(denree.id(), denree.code(), denree.nom(),
                denree.unitePrincipaleId(), List.copyOf(denree.unitesAdmises()))).toList();
    }

    public static PageReponse<RecetteResumeReponse> recettes(Page<RecetteResumeVue> page) {
        return new PageReponse<>(page.elements().stream().map(RecetteMappeur::resume).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    private static RecetteResumeReponse resume(RecetteResumeVue vue) {
        RecetteResumeVue.Identification recette = vue.identification();
        return new RecetteResumeReponse(recette.id(), recette.nom(), recette.typePlatId(), vue.versions().etat().name(),
                vue.versions().active().orElse(null), vue.versions().brouillon().orElse(null), vue.portionsBase(), vue.estGabarit(),
                vue.allergenes().stream().map(allergene -> new AllergenePresenceReponse(allergene.allergeneId(), allergene.presence()))
                        .toList());
    }

    public static RecetteReponse recette(RecetteVue vue) {
        RecetteResumeVue.Identification recette = vue.identification();
        return new RecetteReponse(recette.id(), recette.nom(), recette.typePlatId(), vue.numeros().etat().name(),
                vue.numeros().active().orElse(null), vue.numeros().brouillon().orElse(null), vue.version(),
                vue.versions().stream().map(RecetteMappeur::version).toList());
    }

    private static VersionResumeReponse version(VersionResumeVue vue) {
        return new VersionResumeReponse(vue.numero(), vue.etat().name(), vue.jalons().creeeLe(), vue.jalons().activeeLe().orElse(null),
                vue.jalons().remplaceeLe().orElse(null));
    }

    public static VersionRecetteReponse version(VersionRecetteVue vue) {
        VersionResumeReponse resume = version(vue.lue().resume());
        ContenuVersion contenu = vue.lue().contenu();
        Cuisson cuisson = contenu.preparation().cuisson();
        MaintienQualite maintien = contenu.preparation().maintien();
        return new VersionRecetteReponse(resume.numero(), resume.etat(), resume.creeeLe(), resume.activeeLe(), resume.remplaceeLe(),
                contenu.portionnement().portionsBase().valeur(),
                contenu.portionnement().portion().map(portion -> new QuantiteReponse(portion.valeur(), portion.unite().valeur()))
                        .orElse(null),
                contenu.portionnement().pertes().preparation().pourcentage(), contenu.portionnement().pertes().cuisson().pourcentage(),
                vue.rendement(), cuisson.mode().map(ModeCuissonId::valeur).orElse(null),
                cuisson.tempsPreparation().map(Duree::minutes).orElse(null), cuisson.tempsCuisson().map(Duree::minutes).orElse(null),
                cuisson.temperature().map(Temperature::degres).orElse(null), maintien.consigne().map(Consigne::valeur).orElse(null),
                maintien.temperature().map(Temperature::degres).orElse(null), maintien.dureeMaximale().map(Duree::minutes).orElse(null),
                new EchelleReponse(vue.echelle().portions(), vue.echelle().facteur()),
                vue.ingredients().stream().map(RecetteMappeur::ingredient).toList(),
                contenu.preparation().etapes().stream().map(Etape::texte).toList(),
                contenu.ustensiles().stream().map(ustensile -> new UstensileReponse(ustensile.ustensile().valeur(), ustensile.nombre()))
                        .toList(),
                vue.allergenes().stream().map(allergene -> new AllergeneRecetteReponse(allergene.allergeneId(), allergene.presence(),
                        allergene.denrees())).toList(), contenu.estGabarit());
    }

    private static IngredientReponse ingredient(IngredientEchelonneVue vue) {
        BigDecimal quantite = vue.ingredient().quantite().valeur();
        return new IngredientReponse(vue.rang(), vue.ingredient().denree().valeur(), vue.denree().map(DenreeIngredientVue::code).orElse(null),
                vue.denree().map(DenreeIngredientVue::nom).orElse(null), vue.denree().map(DenreeIngredientVue::categorieId).orElse(null),
                quantite, vue.ingredient().quantite().unite().valeur(), vue.ingredient().precision().map(Precision::valeur).orElse(null),
                vue.quantiteAProduire(), vue.enUnitePrincipale().flatMap(valeur -> vue.denree().map(denree -> new QuantiteReponse(valeur,
                        denree.unitePrincipaleId()))).orElse(null), vue.enUnitePrincipale().isEmpty(),
                vue.composantes().stream().map(RecetteMappeur::composante).toList());
    }

    private static ComposanteReponse composante(ComposanteVue vue) {
        return new ComposanteReponse(vue.denree().valeur(), vue.catalogue().map(DenreeIngredientVue::code).orElse(null),
                vue.catalogue().map(DenreeIngredientVue::nom).orElse(null), vue.quantite().valeur(), vue.quantite().unite().valeur(),
                vue.catalogue().map(denree -> denree.allergenes().entrySet().stream().sorted(Comparator.comparing(
                        (Map.Entry<AllergeneId, PresenceAllergene> entree) -> entree.getKey().valeur())).map(entree ->
                        new AllergenePresenceReponse(entree.getKey().valeur(), entree.getValue().name())).toList()).orElse(List.of()),
                vue.estPrevue(), vue.estRetenue());
    }
}
