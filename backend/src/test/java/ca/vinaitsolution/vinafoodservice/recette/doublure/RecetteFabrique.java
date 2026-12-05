package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Cuisson;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Duree;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.MaintienQualite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Consigne;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ModeCuissonId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Perte;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Pertes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portionnement;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Precision;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Preparation;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitut;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Temperature;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UstensileService;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Recettes et contenus d'essai du module recette (identifiants stables, données fictives). */
public final class RecetteFabrique {

    public static final Acteur AUTEUR = new Acteur("cheffe-essai");
    public static final Instant INSTANT = Instant.parse("2026-12-01T14:00:00Z");
    public static final TypePlatId CASSEROLE = new TypePlatId(UUID.fromString("00000000-0000-4000-8000-00000000c001"));
    public static final TypePlatId VEGETARIEN = new TypePlatId(UUID.fromString("00000000-0000-4000-8000-00000000c002"));
    public static final UniteId KG = new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000a001"));
    public static final UniteId L = new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000a002"));
    public static final UniteId ML = new UniteId(UUID.fromString("00000000-0000-4000-8000-00000000a003"));
    public static final DenreeId POULET = new DenreeId(UUID.fromString("00000000-0000-4000-8000-00000000d001"));
    public static final DenreeId LAIT = new DenreeId(UUID.fromString("00000000-0000-4000-8000-00000000d002"));
    public static final DenreeId FARINE = new DenreeId(UUID.fromString("00000000-0000-4000-8000-00000000d003"));
    public static final DenreeId TOFU = new DenreeId(UUID.fromString("00000000-0000-4000-8000-00000000d004"));
    public static final DenreeId DINDE = new DenreeId(UUID.fromString("00000000-0000-4000-8000-00000000d005"));
    public static final ModeCuissonId FOUR = new ModeCuissonId(UUID.fromString("00000000-0000-4000-8000-00000000f001"));
    public static final UstensileId LOUCHE = new UstensileId(UUID.fromString("00000000-0000-4000-8000-00000000e001"));

    private RecetteFabrique() {
    }

    public static LocataireId locataire() {
        return new LocataireId(UUID.fromString("00000000-0000-4000-8000-0000000000aa"));
    }

    public static Recette nouvelle(String nom) {
        return nouvelle(locataire(), new RecetteId(UUID.nameUUIDFromBytes(nom.getBytes(StandardCharsets.UTF_8))), nom);
    }

    public static Recette nouvelle(LocataireId locataire, RecetteId id, String nom) {
        return Recette.nouvelle(new Recette.Identite(id, locataire), new Recette.Fiche(new NomMets(nom), CASSEROLE), new Portions(10),
                Revision.initiale(AUTEUR, INSTANT));
    }

    /** Recette dont la version 1 est active et complète (version d'agrégat 2). */
    public static Recette active(String nom) {
        return nouvelle(nom).modifierBrouillon(complet(), modification(0)).activerBrouillon(modification(1));
    }

    /** Gabarit (EF-02) dont la version 1 est active (version d'agrégat 2). */
    public static Recette gabaritActif(String nom) {
        return nouvelle(nom).modifierBrouillon(gabarit(), modification(0)).activerBrouillon(modification(1));
    }

    public static Modification modification(long versionLue) {
        return new Modification(new VersionAgregat(versionLue), AUTEUR, INSTANT.plusSeconds(60 * (versionLue + 1)));
    }

    /** Poulet 1,5 kg, lait 500 ml (précisé), farine 0,06 kg ; deux étapes ; four 180 °C ; maintien 60 °C ; pertes 5 % et 10 %. */
    public static ContenuVersion complet() {
        Portionnement portionnement = new Portionnement(new Portions(10), Optional.of(new Quantite(new BigDecimal("0.2"), KG)),
                new Pertes(new Perte(new BigDecimal("5")), new Perte(new BigDecimal("10"))));
        Preparation preparation = new Preparation(new Cuisson(Optional.of(FOUR), Optional.of(new Duree(20)), Optional.of(new Duree(35)),
                Optional.of(new Temperature(new BigDecimal("180")))), new MaintienQualite(Optional.of(new Consigne("Garder à 60 °C")),
                Optional.of(new Temperature(new BigDecimal("60"))), Optional.of(new Duree(120))),
                List.of(new Etape("Saisir le poulet."), new Etape("Napper et cuire.")));
        return new ContenuVersion(portionnement, preparation, List.of(
                new Ingredient(POULET, new Quantite(new BigDecimal("1.5"), KG), Optional.empty()),
                new Ingredient(LAIT, new Quantite(new BigDecimal("500"), ML), Optional.of(new Precision("froid"))),
                new Ingredient(FARINE, new Quantite(new BigDecimal("0.06"), KG), Optional.empty())),
                List.of(new UstensileService(LOUCHE, 1)));
    }

    /** Gabarit (EF-02) : le contenu complet dont le poulet se remplace par 1,2 kg de tofu ou 1,5 kg de dinde. */
    public static ContenuVersion gabarit() {
        ContenuVersion complet = complet();
        Ingredient poulet = complet.ingredients().getFirst();
        Ingredient proteine = new Ingredient(poulet.denree(), poulet.quantite(), Optional.of(new Precision("en cubes")), List.of(
                new Substitut(TOFU, new Quantite(new BigDecimal("1.2"), KG)), new Substitut(DINDE, new Quantite(new BigDecimal("1.5"), KG))));
        return new ContenuVersion(complet.portionnement(), complet.preparation(), List.of(proteine, complet.ingredients().get(1),
                complet.ingredients().getLast()), complet.ustensiles());
    }

    /** Contenu complet sans le lait : poulet et farine. */
    public static ContenuVersion sansLait() {
        ContenuVersion complet = complet();
        return new ContenuVersion(complet.portionnement(), complet.preparation(), List.of(complet.ingredients().getFirst(),
                complet.ingredients().getLast()), complet.ustensiles());
    }
}
