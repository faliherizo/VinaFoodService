package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleRepriseContrat;
import ca.vinaitsolution.vinafoodservice.integration.doublure.RepriseFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SerialisationInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SitesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.CalendrierOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EcritureMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.RegistreLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.LotValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LieuInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferenceInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SiteInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueConsommationPremierPerime;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisationCoutMoyenPondere;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.DenreesInventaireMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration.ControleOuverture;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.LotRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.MouvementRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Reprise de l'inventaire d'ouverture (VF-49, EF-59) sur doublures : contrat de la cible, puis chaque refus sur sa colonne, la
 * portée d'écriture, le site déjà exploité, l'entrée {@code REPRISE} écrite au coût repris avec son lot, l'idempotence.
 */
class RepriseInventaireTest implements CibleRepriseContrat {

    private final LocataireId locataire = InventaireFabrique.locataire();
    private final SiteId camp = InventaireFabrique.site();
    private final SiteId cafeteria = InventaireFabrique.site();
    private final SiteId interdit = InventaireFabrique.site();
    private final UniteId kg = InventaireFabrique.unite();
    private final UniteId caisse = InventaireFabrique.unite();
    private final UniteId gramme = InventaireFabrique.unite();
    private final UniteId litre = InventaireFabrique.unite();
    private final LieuId chambre = new LieuId(UUID.randomUUID());
    private final DenreeInventaireVue farine = new DenreeInventaireVue(UUID.randomUUID(), "EPI-3", "Farine", true,
            new ConversionsDenree(kg, Map.of(caisse.valeur(), new BigDecimal("10"), gramme.valeur(), new BigDecimal("0.001"))));
    private final DenreeInventaireVue retiree = new DenreeInventaireVue(UUID.randomUUID(), "LAI-2", "Lait", false,
            new ConversionsDenree(litre, Map.of()));
    private final MouvementRepositoryMemoire journal = new MouvementRepositoryMemoire();
    private final LotRepositoryMemoire lots = new LotRepositoryMemoire();
    private final HorlogeReglable horloge = new HorlogeReglable(InventaireFabrique.LE);
    /** Dernier jour des périodes que le tenant tient pour closes. */
    private LocalDate closesJusquAu = LocalDate.of(2026, 10, 31);
    private final Map<String, Runnable> avantEcriture = new HashMap<>();
    private final RepriseInventaireAdaptateur cible = assembler();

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
        return List.of(ligne(2, "camp", "epi-3", "10", "kg", "1.80", "", "", ""),
                ligne(3, "CAMP", "EPI-3", "2", "CAISSE", "15", "cf-1", "L-77", "2027-01-15"));
    }

    @Test
    void doitPublierLeGabaritDeLInventaireDOuvertureAuQuatriemeRang() {
        // Act
        var gabarit = cible.gabarit();

        // Assert
        assertThat(gabarit.type()).isEqualTo("inventaire-ouverture");
        assertThat(gabarit.rang()).isEqualTo(4);
        assertThat(gabarit.cleNaturelle()).isEqualTo("site+denree+numero_lot");
        assertThat(gabarit.estDate()).isTrue();
        assertThat(gabarit.colonnes()).filteredOn(ColonneRepriseVue::estObligatoire).extracting(ColonneRepriseVue::nomFr)
                .containsExactly("site", "denree", "quantite", "unite", "cout_unitaire");
    }

    @Test
    void doitRapporterChaqueChampFautifSurSaColonne() {
        // Arrange
        LigneRepriseVue fautive = ligne(2, "NULLE-PART", "INCONNUE", "0", "GALLON", "-1", "CF-1", "L".repeat(41), "2026-13-45");

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(fautive), OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).singleElement().satisfies(verdict -> {
            assertThat(verdict.statut()).isEqualTo(VerdictRepriseVue.Statut.REJETEE);
            assertThat(verdict.erreurs()).containsExactlyInAnyOrder(
                    ErreurRepriseVue.surLaColonne("site", "inventaire.reprise.site-inconnu"),
                    ErreurRepriseVue.surLaColonne("denree", "inventaire.denree.inconnue"),
                    ErreurRepriseVue.surLaColonne("unite", "inventaire.reprise.unite-inconnue"),
                    ErreurRepriseVue.surLaColonne("quantite", "inventaire.reprise.quantite-invalide"),
                    ErreurRepriseVue.surLaColonne("cout_unitaire", "inventaire.cout.invalide"),
                    ErreurRepriseVue.surLaColonne("numero_lot", "inventaire.lot.numero-trop-long"),
                    ErreurRepriseVue.surLaColonne("peremption", "integration.reprise.date-invalide"));
        });
    }

    @Test
    void doitTenirPourInconnuUnSiteOuLUtilisateurNEcritPasLInventaire() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "INTERDIT", "EPI-3", "1", "KG", "2", "", "", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("site", "inventaire.reprise.site-inconnu"));
    }

    @Test
    void doitRefuserUneDenreeRetireeEtUneUniteInconvertible() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "CAMP", "LAI-2", "1", "L", "2", "", "", ""),
                ligne(3, "CAMP", "EPI-3", "1", "L", "2", "", "", ""));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.get(0).erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("denree", "inventaire.denree.inconnue"));
        assertThat(verdicts.get(1).erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("unite", "inventaire.unite.inconvertible"));
    }

    @Test
    void doitRefuserUneQuantiteNulleUneFoisConvertie() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "CAMP", "EPI-3", "0.4", "G", "2", "", "", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(
                ErreurRepriseVue.surLaColonne("quantite", "inventaire.reprise.quantite-invalide"));
    }

    @Test
    void doitRefuserUnCoutQuiDepasseLeMaximumParUnitePrincipale() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "CAMP", "EPI-3", "1000", "G", "2000", "", "", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("cout_unitaire", "inventaire.cout.invalide"));
    }

    @Test
    void doitExigerLeCoutUnitaire() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "CAMP", "EPI-3", "1", "KG", "", "", "", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("cout_unitaire", "inventaire.cout.requis"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1e3", "1000001", "1.2.3"})
    void doitRefuserUnCoutIllisibleOuHorsBornes(String cout) {
        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "CAMP", "EPI-3", "1", "KG", cout, "", "", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("cout_unitaire", "inventaire.cout.invalide"));
    }

    @Test
    void doitAdmettreLaVirguleDecimaleEtUnCoutNul() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "CAMP", "EPI-3", "2,5", "KG", "0", "", "", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).singleElement().extracting(VerdictRepriseVue::statut).isEqualTo(VerdictRepriseVue.Statut.A_APPLIQUER);
    }

    @Test
    void doitRejeterUnLieuQuiNEstPasUnLieuDeStockageDuSite() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "CAMP", "EPI-3", "1", "KG", "2", "CF-9", "L-1", "")),
                OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("lieu", "inventaire.lieu.inconnu"));
    }

    @Test
    void doitRejeterUneCleRepeteeDansLeFichier() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "CAMP", "EPI-3", "1", "KG", "2", "", "L-1", ""),
                ligne(3, "camp", "epi-3", "3", "KG", "2", "", "L-1", ""), ligne(4, "CAMP", "EPI-3", "3", "KG", "2", "", "L-2", ""));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsExactly(VerdictRepriseVue.Statut.A_APPLIQUER,
                VerdictRepriseVue.Statut.REJETEE, VerdictRepriseVue.Statut.A_APPLIQUER);
        assertThat(verdicts.get(1).erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("denree", "integration.reprise.doublon"));
        assertThat(verdicts.get(1).cle()).isEqualTo("CAMP/EPI-3/L-1");
    }

    @Test
    void doitRefuserLOuvertureDUnSiteDejaExploite() {
        // Arrange
        exploiter(cafeteria);

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(ligne(2, "CAF", "EPI-3", "1", "KG", "2", "", "", ""),
                ligne(3, "CAF", "EPI-3", "1", "KG", "2", "", "L-3", "")), OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).allSatisfy(verdict -> assertThat(verdict.erreurs())
                .containsExactly(ErreurRepriseVue.surLaColonne("site", "inventaire.reprise.site-en-exploitation")));
    }

    @Test
    void doitDireDejaPresenteUneLigneRepriseMemeUneFoisLeSiteExploite() {
        // Arrange
        cible.appliquer(locataire, lignesValides(), OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);
        exploiter(camp);

        // Act
        List<VerdictRepriseVue> verdicts = cible.appliquer(locataire, lignesValides(), OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.INCHANGEE);
    }

    @Test
    void doitEcrireUneEntreeRepriseParLigneAuCoutRepriseAvecSonLot() {
        // Act
        cible.appliquer(locataire, lignesValides(), OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Assert
        assertThat(journal.journal()).hasSize(2).allSatisfy(mouvement -> {
            assertThat(mouvement.demande().nature()).isEqualTo(NatureMouvement.ENTREE);
            assertThat(mouvement.demande().justification().origine()).get().extracting(OrigineMouvement::type).isEqualTo(TypeOrigine.REPRISE);
            assertThat(mouvement.ecriture().auteur()).isEqualTo(RepriseFabrique.AUTEUR);
            assertThat(mouvement.ecriture().le()).isEqualTo("2026-12-01T05:00:00Z");
        });
        assertThat(journal.journal()).extracting(mouvement -> mouvement.demande().quantite())
                .usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("10"), new BigDecimal("20"));
        assertThat(journal.journal()).extracting(mouvement -> mouvement.valorisation().coutUnitaire())
                .usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("1.80"), new BigDecimal("1.5"));
        assertThat(lots.soldes(locataire, camp, new DenreeId(farine.id()))).singleElement().satisfies(solde -> {
            assertThat(solde.peremption()).contains(LocalDate.of(2027, 1, 15));
            assertThat(solde.restant()).isEqualByComparingTo("20");
            assertThat(lots.lot(locataire, solde.lot()).orElseThrow().caracteristiques().lieu()).contains(chambre);
        });
    }

    @Test
    void doitDireDejaPresenteUneEntreeQuUneApplicationConcurrenteVientDEcrire() {
        // Arrange
        List<LigneRepriseVue> ligne = List.of(lignesValides().getFirst());
        avantEcriture.put("concurrente", () -> cible.appliquer(locataire, ligne, OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR));

        // Act
        List<VerdictRepriseVue> verdicts = cible.appliquer(locataire, ligne, OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Assert
        assertThat(verdicts).singleElement().extracting(VerdictRepriseVue::statut).isEqualTo(VerdictRepriseVue.Statut.INCHANGEE);
        assertThat(journal.journal()).hasSize(1);
    }

    @Test
    void doitDaterLesMouvementsEtLeLotDuDebutDuJourDOuvertureAuSite() {
        // Act
        List<VerdictRepriseVue> verdicts = cible.appliquer(locataire, lignesValides(), ouverteLe("2026-11-28"), RepriseFabrique.AUTEUR);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.APPLIQUEE);
        assertThat(journal.journal()).hasSize(2).allSatisfy(mouvement -> assertThat(mouvement.ecriture().le())
                .isEqualTo("2026-11-28T05:00:00Z"));
        assertThat(lots.soldes(locataire, camp, new DenreeId(farine.id()))).singleElement().satisfies(solde -> assertThat(
                lots.lot(locataire, solde.lot()).orElseThrow().creation().le()).isEqualTo("2026-11-28T05:00:00Z"));
    }

    @ParameterizedTest
    @CsvSource({"2026-12-02, inventaire.reprise.date-ouverture.future", "2026-10-31, inventaire.reprise.date-ouverture.periode-close"})
    void doitRefuserAuDepotUneDateFutureOuDUnePeriodeCloseSurSonChamp(String jour, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> cible.valider(locataire, lignesValides(), ouverteLe(jour)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("dateOuverture", code)));
    }

    @Test
    void doitRejeterALApplicationLesLignesManquantesDUnePeriodeCloseDepuisLaValidation() {
        // Arrange
        cible.appliquer(locataire, List.of(lignesValides().getFirst()), ouverteLe("2026-11-28"), RepriseFabrique.AUTEUR);
        closesJusquAu = LocalDate.of(2026, 11, 30);

        // Act
        List<VerdictRepriseVue> verdicts = cible.appliquer(locataire, lignesValides(), ouverteLe("2026-11-28"), RepriseFabrique.AUTEUR);

        // Assert
        assertThat(verdicts.get(0).statut()).isEqualTo(VerdictRepriseVue.Statut.INCHANGEE);
        assertThat(verdicts.get(1).erreurs()).containsExactly(ErreurRepriseVue.surLaLigne("inventaire.reprise.date-ouverture.periode-close"));
        assertThat(journal.journal()).hasSize(1);
    }

    @Test
    void doitRejeterUneOuverturePosterieureAuPremierMouvementDuSiteSeulement() {
        // Arrange
        cible.appliquer(locataire, List.of(lignesValides().getFirst()), ouverteLe("2026-11-28"), RepriseFabrique.AUTEUR);
        List<LigneRepriseVue> complement = List.of(lignesValides().getLast(), ligne(4, "CAF", "EPI-3", "1", "KG", "2", "", "", ""));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, complement, ouverteLe("2026-11-29"));

        // Assert
        assertThat(verdicts.get(0).erreurs()).containsExactly(
                ErreurRepriseVue.surLaColonne("site", "inventaire.reprise.date-ouverture.posterieure"));
        assertThat(verdicts.get(1).statut()).isEqualTo(VerdictRepriseVue.Statut.A_APPLIQUER);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-11-28", "2026-11-20"})
    void doitAdmettreUnComplementDuMemeJourOuAnterieur(String jour) {
        // Arrange
        cible.appliquer(locataire, List.of(lignesValides().getFirst()), ouverteLe("2026-11-28"), RepriseFabrique.AUTEUR);

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, List.of(lignesValides().getLast()), ouverteLe(jour));

        // Assert
        assertThat(verdicts).singleElement().extracting(VerdictRepriseVue::statut).isEqualTo(VerdictRepriseVue.Statut.A_APPLIQUER);
    }

    @Test
    void doitDireDejaPresentesLesMemesLignesDeposeesAUneAutreDate() {
        // Arrange
        cible.appliquer(locataire, lignesValides(), ouverteLe("2026-11-28"), RepriseFabrique.AUTEUR);

        // Act
        List<VerdictRepriseVue> verdicts = cible.appliquer(locataire, lignesValides(), OptionsRepriseVue.AUCUNE, RepriseFabrique.AUTEUR);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsOnly(VerdictRepriseVue.Statut.INCHANGEE);
        assertThat(journal.journal()).hasSize(2);
    }

    private static OptionsRepriseVue ouverteLe(String jour) {
        return new OptionsRepriseVue(false, Optional.of(LocalDate.parse(jour)));
    }

    /** Valeurs dans l'ordre du gabarit : site, denree, quantite, unite, cout_unitaire, lieu, numero_lot, peremption. */
    private static LigneRepriseVue ligne(int numero, String... valeurs) {
        List<String> colonnes = List.of("site", "denree", "quantite", "unite", "cout_unitaire", "lieu", "numero_lot", "peremption");
        Map<String, String> parColonne = new HashMap<>();
        for (int rang = 0; rang < colonnes.size(); rang++) {
            parColonne.put(colonnes.get(rang), valeurs[rang]);
        }
        return new LigneRepriseVue(numero, parColonne);
    }

    private void exploiter(SiteId site) {
        new EcritureMouvements(journal, new PolitiqueValorisationCoutMoyenPondere(), UUID::randomUUID, new RegistreLots(lots,
                new PolitiqueConsommationPremierPerime(), UUID::randomUUID)).ajouter(new Ecriture(locataire, site, InventaireFabrique.CHEF,
                InventaireFabrique.LE), InventaireFabrique.entree(new DenreeId(farine.id()), "1", "2"));
    }

    private RepriseInventaireAdaptateur assembler() {
        SitesInventaire sites = new SitesInventaire() {
            @Override
            public Optional<SiteInventaireVue> site(LocataireId lu, SiteId site) {
                return sites(lu).stream().filter(candidat -> candidat.id().equals(site.valeur())).findFirst();
            }

            @Override
            public List<SiteInventaireVue> sites(LocataireId lu) {
                return List.of(new SiteInventaireVue(camp.valeur(), "CAMP", "Camp", "America/Toronto"),
                        new SiteInventaireVue(cafeteria.valeur(), "CAF", "Cafétéria", "America/Toronto"),
                        new SiteInventaireVue(interdit.valeur(), "INTERDIT", "Site d'un autre prestataire", "America/Toronto"));
            }
        };
        ContexteInventaire contexte = new ContexteInventaire(permission -> Optional.of(Set.of(camp.valeur(), cafeteria.valeur())), sites);
        DenreesInventaireMemoire denrees = new DenreesInventaireMemoire(farine, retiree);
        ControleOuverture.Sources sources = new ControleOuverture.Sources(contexte,
                (lu, site) -> site.equals(camp) ? List.of(new LieuInventaireVue(chambre.valeur(), "CF-1", "Chambre froide")) : List.of(),
                (lu, role) -> role == RoleReference.UNITES ? List.of(unite(kg, "KG", true), unite(caisse, "CAISSE", true),
                        unite(gramme, "G", true), unite(litre, "L", true), unite(InventaireFabrique.unite(), "GALLON", false)) : List.of(),
                denrees);
        EcritureMouvements ecriture = new EcritureMouvements(journal, new PolitiqueValorisationCoutMoyenPondere(), UUID::randomUUID,
                new RegistreLots(lots, new PolitiqueConsommationPremierPerime(), UUID::randomUUID));
        EnvironnementEcriture environnement = new EnvironnementEcriture(verrou(), ecriture, new HorlogeReglable(InventaireFabrique.LE),
                UUID::randomUUID);
        return new RepriseInventaireAdaptateur(sources, journal, new EnregistrerMouvementGestionnaire(denrees, environnement,
                new LotValidation(denrees, sources.lieux())), new CalendrierOuverture((lu, jour, aujourdhui) -> !jour.isAfter(closesJusquAu),
                horloge));
    }

    /** Verrou du site ; une écriture concurrente préparée par l'essai a lieu juste avant le traitement, une seule fois. */
    private SerialisationInventaire verrou() {
        return new SerialisationInventaire() {
            @Override
            public <T> T sousVerrou(LocataireId verrouille, SiteId site, Supplier<T> traitement) {
                Optional.ofNullable(avantEcriture.remove("concurrente")).ifPresent(Runnable::run);
                return traitement.get();
            }
        };
    }

    private static ReferenceInventaireVue unite(UniteId unite, String code, boolean estEnVigueur) {
        return new ReferenceInventaireVue(unite.valeur(), code, Map.of("fr-CA", code), estEnVigueur);
    }
}
