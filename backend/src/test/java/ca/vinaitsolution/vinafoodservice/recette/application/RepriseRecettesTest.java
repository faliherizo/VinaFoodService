package ca.vinaitsolution.vinafoodservice.recette.application;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeRepertorieeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleRepriseContrat;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ActiverBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.critere.CriteresRecettes;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.CreerRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.EditionRecetteGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.ModifierBrouillonGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.ContenuValidation;
import ca.vinaitsolution.vinafoodservice.recette.application.validator.FicheValidation;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteLectureMemoire;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.integration.adaptateur.RepriseRecettesAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Reprise des recettes (VF-29, EF-59) : contrat de la cible, regroupement des lignes par mets et activation, sur doublures. */
class RepriseRecettesTest implements CibleRepriseContrat {

    private static final OptionsRepriseVue ACTIVEES = new OptionsRepriseVue(true, Optional.empty());
    private static final String CASSEROLE = code(RecetteFabrique.CASSEROLE.valeur());
    private static final String KG = code(RecetteFabrique.KG.valeur());
    private static final String ML = code(RecetteFabrique.ML.valeur());

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final RecetteRepositoryMemoire recettes = new RecetteRepositoryMemoire();
    private final RecetteDoublures.Denrees denrees = RecetteDoublures.denrees();
    private final RecetteDoublures.References references = RecetteDoublures.references();
    private final EditionRecetteGestionnaire.Services services = new EditionRecetteGestionnaire.Services(recettes,
            RecetteDoublures.Portee.complete(), new HorlogeReglable(RecetteFabrique.INSTANT));
    private final RepriseRecettesAdaptateur cible = new RepriseRecettesAdaptateur(
            new RepriseRecettesAdaptateur.Sources(references, new Repertoire(), new RecetteLectureMemoire(recettes)),
            new RepriseRecettesAdaptateur.Commandes(new CreerRecetteGestionnaire(services, new FicheValidation(references), UUID::randomUUID),
                    new ModifierBrouillonGestionnaire(services, new ContenuValidation(references, denrees)),
                    new ActiverBrouillonGestionnaire(services, denrees)));

    @Override
    public CibleReprise cible() {
        return cible;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }

    @Override
    public List<LigneRepriseVue> lignesValides() {
        return List.of(ligne(2, "Pâté chinois", "pro-0001", "2", "Cuire au four"), ligne(3, "Pouding chômeur", "LAI-0002", "250", ""));
    }

    @Test
    void doitCreerUneRecetteParMetsAvecSesIngredientsEtSesEtapesPuisLActiver() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "Pâté chinois", "PRO-0001", "2", "Cuire au four"),
                ligne(3, "pâté chinois", "PRO-0005", "1", "Servir"));

        // Act
        List<VerdictRepriseVue> verdicts = cible.appliquer(locataire, lignes, ACTIVEES, RecetteFabrique.AUTEUR);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.APPLIQUEE);
        assertThat(new RecetteLectureMemoire(recettes).recettes(locataire, new CriteresRecettes(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty()), new Pagination(1, 10)).elements()).singleElement().satisfies(recette -> {
                    assertThat(recette.versions().active()).contains(1);
                    assertThat(recette.denrees()).hasSize(2);
                });
    }

    @Test
    void doitRejeterEntiereUneRecetteDontUneLigneEstFautive() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "Pâté chinois", "PRO-0001", "2", "Cuire"),
                ligne(3, "Pâté chinois", "ZZZ-9", "1", ""));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(ErreurRepriseVue.surLaLigne("recette.reprise.recette-rejetee"));
        assertThat(verdicts.get(1).erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("denree", "recette.ingredient.denree-inconnue"));
    }

    @Test
    void doitRejeterToutLeLotQuandUneLigneNeNommeAucuneRecette() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "Pâté chinois", "PRO-0001", "2", "Cuire"), ligne(3, "", "PRO-0001", "1", ""));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.REJETEE);
    }

    @Test
    void doitRefuserUneFicheQuiChangeDUneLigneALAutre() {
        // Arrange
        Map<String, String> autre = new HashMap<>(ligne(3, "Pâté chinois", "PRO-0005", "1", "").valeurs());
        autre.put("portions", "12");
        List<LigneRepriseVue> lignes = List.of(ligne(2, "Pâté chinois", "PRO-0001", "2", "Cuire"), new LigneRepriseVue(3, autre));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.get(1).erreurs()).contains(ErreurRepriseVue.surLaColonne("portions", "recette.reprise.fiche-incoherente"));
    }

    @Test
    void doitRapporterUneUniteSansConversionEtUneLigneVide() {
        // Arrange
        Map<String, String> sansConversion = new HashMap<>(ligne(2, "Pâté chinois", "PRO-0001", "2", "").valeurs());
        sansConversion.put("unite", ML);
        List<LigneRepriseVue> lignes = List.of(new LigneRepriseVue(2, sansConversion), ligne(3, "Pâté chinois", "", "", ""));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).contains(ErreurRepriseVue.surLaColonne("unite",
                "recette.ingredient.unite-sans-conversion"));
        assertThat(verdicts.get(1).erreurs()).contains(ErreurRepriseVue.surLaLigne("recette.reprise.ligne-vide"));
    }

    @Test
    void doitRapporterChaqueChampFautifDUneRecetteSurSaLigne() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(
                saisie(2, Map.of("type_plat", "INCONNU", "portions", "abc", "denree", "PRO-0001", "quantite", "x", "unite", KG)),
                saisie(3, Map.of("type_plat", CASSEROLE, "denree", "", "quantite", "1", "unite", "ZZZ")),
                saisie(4, Map.of("denree", "PRO-0001", "quantite", "-1", "unite", KG)));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, ACTIVEES);

        // Assert
        assertThat(codes(verdicts.getFirst())).contains("recette.type-plat.inconnu", "recette.ingredient.quantite-invalide",
                "recette.version.incomplete");
        assertThat(codes(verdicts.get(1))).contains("recette.reprise.fiche-incoherente", "recette.reprise.denree-requise",
                "recette.unite.inconnue");
        assertThat(verdicts.get(2).erreurs()).extracting(erreur -> erreur.colonne().orElseThrow()).contains("quantite");
    }

    @Test
    void doitBornerLesIngredientsEtLesEtapesDUneRecette() {
        // Arrange
        List<LigneRepriseVue> lignes = IntStream.rangeClosed(2, 64)
                .mapToObj(numero -> ligne(numero, "Grand ragoût", "PRO-0001", "1", "Étape " + numero)).toList();

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(codes(verdicts.getFirst())).contains("recette.etapes.trop-nombreuses");
        assertThat(codes(verdicts.getFirst())).anyMatch(code -> code.contains("ingredient"));
    }

    @Test
    void doitSeparerIngredientsEtEtapesEtExigerLesDeuxPourActiver() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "Soupe fictive", "PRO-0001", "1", ""), ligne(3, "Soupe fictive", "", "", "Servir"),
                saisie(4, Map.of("recette", "Bouillon fictif", "denree", "", "quantite", "", "unite", KG)),
                saisie(5, Map.of("recette", "Bouillon fictif", "unite", "ZZZ")),
                ligne(6, "Fond fictif", "PRO-0001", "1", ""));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, ACTIVEES);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsExactly(VerdictRepriseVue.Statut.A_APPLIQUER,
                VerdictRepriseVue.Statut.A_APPLIQUER, VerdictRepriseVue.Statut.REJETEE, VerdictRepriseVue.Statut.REJETEE,
                VerdictRepriseVue.Statut.REJETEE);
        assertThat(codes(verdicts.get(2))).contains("recette.reprise.denree-requise");
        assertThat(codes(verdicts.get(3))).contains("recette.unite.inconnue");
        assertThat(codes(verdicts.get(4))).containsExactly("recette.version.incomplete");
    }

    private static LigneRepriseVue saisie(int numero, Map<String, String> remplacees) {
        Map<String, String> valeurs = new HashMap<>(ligne(numero, "Ragoût fictif", "PRO-0001", "1", "").valeurs());
        valeurs.putAll(remplacees);
        return new LigneRepriseVue(numero, valeurs);
    }

    private static List<String> codes(VerdictRepriseVue verdict) {
        return verdict.erreurs().stream().map(ErreurRepriseVue::code).toList();
    }

    /** Valeurs dans l'ordre : recette, denree, quantite, etape ; le type de plat, les portions et l'unité sont déduits. */
    private static LigneRepriseVue ligne(int numero, String... champs) {
        String denree = champs[1];
        Map<String, String> valeurs = new HashMap<>(Map.of("recette", champs[0], "type_plat", CASSEROLE, "portions", "10",
                "etape", champs[3], "denree", denree, "quantite", champs[2], "unite", denree.isEmpty() ? "" : uniteDe(denree)));
        return new LigneRepriseVue(numero, valeurs);
    }

    private static String uniteDe(String denree) {
        return denree.toUpperCase(Locale.ROOT).startsWith("LAI") ? ML : KG;
    }

    private static String code(UUID valeur) {
        return "V-" + valeur.toString().substring(32);
    }

    /** Répertoire du catalogue d'essai : les denrées des doublures du bottin, par code. */
    private final class Repertoire implements RepertoireDenrees {

        @Override
        public List<DenreeRepertorieeVue> denrees(LocataireId locataire, Set<UUID> identifiants) {
            return List.of();
        }

        @Override
        public Set<UUID> contenantAllergene(LocataireId locataire, String allergeneId) {
            return Set.of();
        }

        @Override
        public List<DenreeRepertorieeVue> parCodes(LocataireId locataire, Set<String> codes) {
            return denrees.denrees(locataire, Set.of(RecetteFabrique.POULET.valeur(), RecetteFabrique.LAIT.valeur(),
                    RecetteFabrique.DINDE.valeur())).values().stream().filter(denree -> codes.contains(denree.code()))
                    .map(denree -> new DenreeRepertorieeVue(denree.id(), denree.code(), denree.nom(), denree.estActive(),
                            denree.categorieId(), denree.unitePrincipaleId(), denree.conversions(), Map.of(), Optional.empty()))
                    .toList();
        }

        @Override
        public List<DenreeRepertorieeVue> rechercher(LocataireId locataire, String texte) {
            return List.of();
        }
    }
}
