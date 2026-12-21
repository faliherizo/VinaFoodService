package ca.vinaitsolution.vinafoodservice.catalogue.application;

import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.CreerDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.application.commande.gestionnaire.EditionDenreeGestionnaire;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.DenreeRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.RepertoireDenreesMemoire;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.integration.adaptateur.RepriseDenreesAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleRepriseContrat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Reprise des denrées (VF-29, EF-59) : contrat de la cible et contrôles propres au catalogue, sur doublures. */
class RepriseDenreesTest implements CibleRepriseContrat {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final DenreeRepositoryMemoire memoire = new DenreeRepositoryMemoire();
    private final ReferencesFixes references = new ReferencesFixes();
    private final RepriseDenreesAdaptateur cible = new RepriseDenreesAdaptateur(references, new RepertoireDenreesMemoire(memoire),
            new CreerDenreeGestionnaire(new EditionDenreeGestionnaire.Services(memoire, references, permission -> true,
                    new HorlogeReglable(CatalogueFabrique.INSTANT)), UUID::randomUUID));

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
        return List.of(ligne(2, "rep-0001", "Riz basmati", "viandes", "kg"), ligne(3, "REP-0002", "Orge perlé", "VIANDES", "KG"));
    }

    @Test
    void doitRapporterChaqueChampFautifSurSaColonne() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "", "", "EPICES", "GALLON"));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).singleElement().satisfies(verdict -> assertThat(verdict.erreurs())
                .extracting(erreur -> erreur.colonne().orElseThrow())
                .containsExactly("code", "nom", "categorie", "unite_principale"));
    }

    @Test
    void doitRejeterUnCodeRepeteDansLeFichier() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "REP-1", "Riz", "VIANDES", "KG"), ligne(3, "rep-1", "Riz bis", "VIANDES", "KG"));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.get(1).erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("code", "integration.reprise.doublon"));
        assertThat(verdicts.getFirst().statut()).isEqualTo(VerdictRepriseVue.Statut.A_APPLIQUER);
    }

    @Test
    void doitCreerLaDenreeAvecSaCategorieEtSonUnite() {
        // Act
        cible.appliquer(locataire, List.of(ligne(2, "REP-9", "Riz", "VIANDES", "KG")), OptionsRepriseVue.AUCUNE, CatalogueFabrique.AUTEUR);

        // Assert
        assertThat(new RepertoireDenreesMemoire(memoire).parCodes(locataire, Set.of("REP-9"))).singleElement()
                .satisfies(denree -> {
                    assertThat(denree.categorieId()).isEqualTo(ReferencesFixes.VIANDES.id());
                    assertThat(denree.unitePrincipaleId()).isEqualTo(ReferencesFixes.KG.id());
                });
    }

    @Test
    void doitLaisserIntacteUneLigneRejeteeALApplication() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.appliquer(locataire, List.of(ligne(2, "REP-8", "Riz", "INCONNUE", "KG")),
                OptionsRepriseVue.AUCUNE,
                CatalogueFabrique.AUTEUR);

        // Assert
        assertThat(verdicts).singleElement().extracting(VerdictRepriseVue::statut).isEqualTo(VerdictRepriseVue.Statut.REJETEE);
    }

    /** Valeurs dans l'ordre du gabarit : code, nom, categorie, unite_principale. */
    private static LigneRepriseVue ligne(int numero, String... valeurs) {
        return new LigneRepriseVue(numero, Map.of("code", valeurs[0], "nom", valeurs[1], "categorie", valeurs[2],
                "unite_principale", valeurs[3]));
    }
}
