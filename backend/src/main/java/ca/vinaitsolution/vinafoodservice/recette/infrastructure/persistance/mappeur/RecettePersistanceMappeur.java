package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Consigne;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Cuisson;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Duree;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.JalonsVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.MaintienQualite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ModeCuissonId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Perte;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Pertes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portionnement;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Precision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Preparation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Temperature;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileService;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.ContenuVersionJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.IngredientJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.SubstitutJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.UstensileVersionJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** Entités JPA ⇄ agrégat {@link Recette} et contenu d'une version (les valeurs relues de la base sont déjà dans leurs bornes). */
public final class RecettePersistanceMappeur {

    private RecettePersistanceMappeur() {
    }

    public static RecetteJpa.Fiche fiche(Recette recette) {
        return new RecetteJpa.Fiche(recette.fiche().nom().valeur(), recette.fiche().nom().normalise(),
                recette.fiche().typePlat().valeur());
    }

    public static RecetteJpa.Suivi suivi(Revision revision) {
        return new RecetteJpa.Suivi(revision.version().numero(), revision.auteur().map(Acteur::sujet).orElse(null), revision.le());
    }

    public static Revision revision(RecetteJpa.Suivi suivi) {
        return new Revision(new VersionAgregat(suivi.version()), Optional.ofNullable(suivi.modifiePar()).map(Acteur::new),
                suivi.modifieLe());
    }

    public static VersionRecetteJpa.Cle cle(Recette recette, VersionRecette version) {
        return new VersionRecetteJpa.Cle(recette.locataire().valeur(), recette.id().valeur(), version.numero());
    }

    public static VersionRecetteJpa.Cycle cycle(VersionRecette version) {
        JalonsVersion jalons = version.jalons();
        return new VersionRecetteJpa.Cycle(version.etat().name(), jalons.creeeLe(), jalons.activeeLe().orElse(null),
                jalons.remplaceeLe().orElse(null));
    }

    public static ContenuVersionJpa contenu(ContenuVersion contenu) {
        Portionnement portionnement = contenu.portionnement();
        Cuisson cuisson = contenu.preparation().cuisson();
        MaintienQualite maintien = contenu.preparation().maintien();
        return new ContenuVersionJpa(new ContenuVersionJpa.Portionnement(portionnement.portionsBase().valeur(),
                portionnement.portion().map(Quantite::valeur).orElse(null),
                portionnement.portion().map(portion -> portion.unite().valeur()).orElse(null),
                new ContenuVersionJpa.Pertes(portionnement.pertes().preparation().pourcentage(),
                        portionnement.pertes().cuisson().pourcentage())),
                new ContenuVersionJpa.Cuisson(cuisson.mode().map(ModeCuissonId::valeur).orElse(null),
                        cuisson.tempsPreparation().map(Duree::minutes).orElse(null), cuisson.tempsCuisson().map(Duree::minutes).orElse(null),
                        cuisson.temperature().map(Temperature::degres).orElse(null)),
                new ContenuVersionJpa.Maintien(maintien.consigne().map(Consigne::valeur).orElse(null),
                        maintien.temperature().map(Temperature::degres).orElse(null),
                        maintien.dureeMaximale().map(Duree::minutes).orElse(null)));
    }

    public static VersionRecetteJpa.Lignes lignes(ContenuVersion contenu) {
        return new VersionRecetteJpa.Lignes(contenu.ingredients().stream().map(ingredient -> new IngredientJpa(
                        ingredient.denree().valeur(), ingredient.quantite().valeur(), ingredient.quantite().unite().valeur(),
                        ingredient.precision().map(Precision::valeur).orElse(null))).toList(),
                substituts(contenu.ingredients()),
                contenu.preparation().etapes().stream().map(Etape::texte).toList(),
                contenu.ustensiles().stream().map(ustensile -> new UstensileVersionJpa(ustensile.ustensile().valeur(),
                        ustensile.nombre())).toList());
    }

    /** Substituts à plat, positionnés par le rang de leur ingrédient (à partir de 1) et leur ordre (à partir de 1). */
    private static List<SubstitutJpa> substituts(List<Ingredient> ingredients) {
        List<SubstitutJpa> lignes = new ArrayList<>();
        for (int rang = 1; rang <= ingredients.size(); rang++) {
            List<Substitut> substituts = ingredients.get(rang - 1).substituts();
            for (int ordre = 1; ordre <= substituts.size(); ordre++) {
                Substitut substitut = substituts.get(ordre - 1);
                lignes.add(new SubstitutJpa(new SubstitutJpa.Position(rang, ordre), substitut.denree().valeur(),
                        substitut.quantite().valeur(), substitut.quantite().unite().valeur()));
            }
        }
        return lignes;
    }

    /** Version telle qu'elle naît : brouillon, avec son contenu et ses lignes (les déclencheurs n'en admettent pas ailleurs). */
    public static VersionRecetteJpa naissance(Recette recette, VersionRecette version) {
        return new VersionRecetteJpa(cle(recette, version), new VersionRecetteJpa.Cycle(EtatVersion.BROUILLON.name(),
                version.jalons().creeeLe(), null, null), contenu(version.contenu()), lignes(version.contenu()));
    }

    public static Recette recette(RecetteJpa ligne, List<VersionRecetteJpa> versions) {
        RecetteJpa.Fiche fiche = ligne.fiche();
        return new Recette(new Recette.Identite(new RecetteId(ligne.cle().id()), new LocataireId(ligne.cle().locataireId())),
                new Recette.Fiche(new NomMets(fiche.nom()), new TypePlatId(fiche.typePlatId())),
                versions.stream().map(RecettePersistanceMappeur::version).toList(), revision(ligne.suivi()));
    }

    public static VersionRecette version(VersionRecetteJpa ligne) {
        VersionRecetteJpa.Cycle cycle = ligne.cycle();
        return new VersionRecette(ligne.cle().numero(), EtatVersion.valueOf(cycle.etat()), contenu(ligne),
                new JalonsVersion(cycle.creeeLe(), Optional.ofNullable(cycle.activeeLe()), Optional.ofNullable(cycle.remplaceeLe())));
    }

    public static ContenuVersion contenu(VersionRecetteJpa ligne) {
        ContenuVersionJpa contenu = ligne.contenu();
        VersionRecetteJpa.Lignes lignes = ligne.lignes();
        return new ContenuVersion(portionnement(contenu.portionnement()), new Preparation(cuisson(contenu.cuisson()),
                maintien(contenu.maintien()), lignes.etapes().stream().map(Etape::new).toList()),
                ingredients(lignes),
                lignes.ustensiles().stream().map(ustensile -> new UstensileService(new UstensileId(ustensile.ustensileId()),
                        ustensile.nombre())).toList());
    }

    private static Portionnement portionnement(ContenuVersionJpa.Portionnement lu) {
        Optional<Quantite> portion = Optional.ofNullable(lu.portionValeur())
                .map(valeur -> new Quantite(valeur, new UniteId(lu.portionUniteId())));
        return new Portionnement(new Portions(lu.portionsBase()), portion,
                new Pertes(new Perte(lu.pertes().preparation()), new Perte(lu.pertes().cuisson())));
    }

    private static Cuisson cuisson(ContenuVersionJpa.Cuisson lue) {
        return new Cuisson(Optional.ofNullable(lue.modeId()).map(ModeCuissonId::new), Optional.ofNullable(lue.tempsPreparation()).map(Duree::new),
                Optional.ofNullable(lue.tempsCuisson()).map(Duree::new), Optional.ofNullable(lue.temperature()).map(Temperature::new));
    }

    private static MaintienQualite maintien(ContenuVersionJpa.Maintien lu) {
        return new MaintienQualite(Optional.ofNullable(lu.consigne()).map(Consigne::new),
                Optional.ofNullable(lu.temperature()).map(Temperature::new), Optional.ofNullable(lu.dureeMaximale()).map(Duree::new));
    }

    private static List<Ingredient> ingredients(VersionRecetteJpa.Lignes lignes) {
        Map<Integer, List<Substitut>> parRang = lignes.substituts().stream().sorted(Comparator.comparingInt(SubstitutJpa::ordre))
                .collect(Collectors.groupingBy(SubstitutJpa::rang, Collectors.mapping(substitut -> new Substitut(
                        new DenreeId(substitut.denreeId()), new Quantite(substitut.quantite(), new UniteId(substitut.uniteId()))),
                        Collectors.toList())));
        List<Ingredient> ingredients = new ArrayList<>();
        for (IngredientJpa ligne : lignes.ingredients()) {
            ingredients.add(new Ingredient(new DenreeId(ligne.denreeId()), new Quantite(ligne.quantite(), new UniteId(ligne.uniteId())),
                    Optional.ofNullable(ligne.precision()).map(Precision::new), parRang.getOrDefault(ingredients.size() + 1, List.of())));
        }
        return ingredients;
    }
}
