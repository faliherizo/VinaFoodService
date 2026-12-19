package ca.vinaitsolution.vinafoodservice.synchronisation.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeLotHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.application.vue.JourneeHorsLigneVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.CongelationSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.InscriptionLotSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.LotSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.OperationSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.PaquetSiteReponse;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.ProductionSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SortieCongelationSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.dto.SurplusSynchronisationDemande;
import ca.vinaitsolution.vinafoodservice.synchronisation.api.mappeur.SynchronisationMappeur;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.PaquetSiteVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Traduction des saisies et des données des registres de la tablette (VF-40). */
class RegistresSynchronisationMappeurTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Acteur CHEF = new Acteur("chef-nord");
    private static final Instant SAISIE = Instant.parse("2026-12-19T10:00:00Z");
    private static final LocalDate JOUR = LocalDate.of(2026, 12, 19);
    private static final UUID SITE = UUID.randomUUID();
    private static final UUID REPAS = UUID.randomUUID();
    private static final UUID RECETTE = UUID.randomUUID();

    @Test
    void doitTraduireChaqueSaisieDesRegistres() {
        // Arrange
        UUID lieu = UUID.randomUUID();
        UUID surplus = UUID.randomUUID();
        UUID congelation = UUID.randomUUID();
        UUID denree = UUID.randomUUID();
        LotSynchronisationDemande demande = new LotSynchronisationDemande(List.of(
                new Registre("PRODUCTION_REPAS", new ProductionSynchronisationDemande(SITE, JOUR, REPAS, RECETTE, BigDecimal.TEN,
                        BigDecimal.TEN, BigDecimal.ONE, "Relève", SAISIE), null, null, null, null).demande(),
                new Registre("SURPLUS_REPAS", null, new SurplusSynchronisationDemande(SITE, JOUR, REPAS, RECETTE, BigDecimal.TWO, lieu, null),
                        null, null, null).demande(),
                new Registre("CONGELATION_SURPLUS", null, null, new CongelationSynchronisationDemande(SITE, surplus, BigDecimal.ONE, JOUR,
                        null, lieu, "Bac 2"), null, null).demande(),
                new Registre("SORTIE_CONGELATION", null, null, null, new SortieCongelationSynchronisationDemande(congelation,
                        BigDecimal.ONE, SAISIE), null).demande(),
                new Registre("INSCRIPTION_LOT", null, null, null, null, new InscriptionLotSynchronisationDemande(SITE, denree,
                        BigDecimal.TEN, null, JOUR.plusDays(9), "L-9", lieu)).demande()));

        // Act
        List<SynchroniserLotCommande.Charge> charges = SynchronisationMappeur.commande(LOCATAIRE, demande, CHEF).operations().stream()
                .map(SynchroniserLotCommande.OperationSaisie::charge).toList();

        // Assert
        assertThat(charges).containsExactly(
                new SynchroniserLotCommande.ProductionRepas(new RegistresProductionHorsLigne.Production(
                        new RegistresProductionHorsLigne.Repas(SITE, JOUR, REPAS), RECETTE, new RegistresProductionHorsLigne.Portions(
                        BigDecimal.TEN, Optional.of(BigDecimal.TEN), Optional.of(BigDecimal.ONE), Optional.of("Relève")),
                        Optional.of(SAISIE))),
                new SynchroniserLotCommande.SurplusRepas(new RegistresProductionHorsLigne.Surplus(new RegistresProductionHorsLigne.Repas(
                        SITE, JOUR, REPAS), RECETTE, BigDecimal.TWO, new RegistresProductionHorsLigne.Conservation(Optional.of(lieu),
                        Optional.empty()))),
                new SynchroniserLotCommande.CongelationSurplus(new CongelationsHorsLigne.Congelation(SITE, surplus,
                        Optional.of(BigDecimal.ONE), new CongelationsHorsLigne.Rangement(Optional.of(JOUR), Optional.empty(),
                        Optional.of(lieu), Optional.of("Bac 2")))),
                new SynchroniserLotCommande.SortieCongelation(new CongelationsHorsLigne.Sortie(congelation, Optional.of(BigDecimal.ONE),
                        Optional.of(SAISIE))),
                new SynchroniserLotCommande.InscriptionLot(new LotsHorsLigne.Lot(SITE, denree, new LotsHorsLigne.Quantite(
                        Optional.of(BigDecimal.TEN), Optional.empty()), new LotsHorsLigne.Caracteristiques(Optional.of(JOUR.plusDays(9)),
                        Optional.of("L-9"), Optional.of(lieu)))));
    }

    @Test
    void doitExigerLesReferencesDeChaqueSaisieDesRegistres() {
        // Arrange
        LotSynchronisationDemande demande = new LotSynchronisationDemande(List.of(
                new Registre("PRODUCTION_REPAS", null, null, null, null, null).demande(),
                new Registre("PRODUCTION_REPAS", new ProductionSynchronisationDemande(SITE, JOUR, REPAS, null, BigDecimal.TEN, null, null,
                        null, null), null, null, null, null).demande(),
                new Registre("SURPLUS_REPAS", null, new SurplusSynchronisationDemande(SITE, null, REPAS, RECETTE, BigDecimal.ONE, null, null),
                        null, null, null).demande(),
                new Registre("SURPLUS_REPAS", null, null, null, null, null).demande(),
                new Registre("CONGELATION_SURPLUS", null, null, new CongelationSynchronisationDemande(SITE, null, BigDecimal.ONE, null,
                        null, null, null), null, null).demande(),
                new Registre("CONGELATION_SURPLUS", null, null, null, null, null).demande(),
                new Registre("SORTIE_CONGELATION", null, null, null, new SortieCongelationSynchronisationDemande(null, BigDecimal.ONE,
                        null), null).demande(),
                new Registre("SORTIE_CONGELATION", null, null, null, null, null).demande(),
                new Registre("INSCRIPTION_LOT", null, null, null, null, new InscriptionLotSynchronisationDemande(null, UUID.randomUUID(),
                        BigDecimal.ONE, null, null, null, null)).demande(),
                new Registre("INSCRIPTION_LOT", null, null, null, null, null).demande()));

        // Act
        List<String> champs = champsRefuses(demande);

        // Assert
        assertThat(champs).containsExactly("operations[0].production", "operations[1].production", "operations[2].surplus",
                "operations[3].surplus", "operations[4].congelation", "operations[5].congelation", "operations[6].sortie",
                "operations[7].sortie", "operations[8].lot", "operations[9].lot");
    }

    @Test
    void doitTraduireLesRegistresDuPaquet() {
        // Arrange
        UUID lieu = UUID.randomUUID();
        PaquetSiteVue.Registres registres = new PaquetSiteVue.Registres(
                List.of(new LieuStockageVue(lieu, SITE, "CONG-1", "Congélateur 1", Optional.empty())),
                Optional.of(new JourneeHorsLigneVue(JOUR, List.of(new JourneeHorsLigneVue.TypeRepas(REPAS, "DINER", Map.of("fr-CA", "Dîner"))),
                        List.of(new JourneeHorsLigneVue.ProductionDuJour(REPAS, RECETTE, "Pâté chinois", new JourneeHorsLigneVue.Portions(
                                BigDecimal.TEN, Optional.empty(), Optional.empty()), SAISIE)), 15)),
                Optional.of(new CongelationHorsLigneVue(List.of(new CongelationHorsLigneVue.Duree(UUID.randomUUID(), "P3M")),
                        List.of(new CongelationHorsLigneVue.SurplusCongelable(UUID.randomUUID(), "Pâté chinois", JOUR, BigDecimal.TWO)),
                        List.of(new CongelationHorsLigneVue.SurplusCongele(UUID.randomUUID(), "Soupe", BigDecimal.ONE, JOUR.plusDays(90),
                                "Congélateur 1")))),
                Optional.of(List.of(new DenreeLotHorsLigneVue(UUID.randomUUID(), "Farine", UUID.randomUUID()))));
        PaquetSiteVue paquet = new PaquetSiteVue(new PaquetSiteVue.SiteTelecharge(SITE, "Camp"), new PaquetSiteVue.Validite(SAISIE,
                SAISIE.plusSeconds(3600), 1), List.of(), List.of(), Optional.empty(), registres);

        // Act
        PaquetSiteReponse reponse = SynchronisationMappeur.paquet(paquet);

        // Assert
        assertThat(reponse.lieux()).singleElement().satisfies(lu -> assertThat(List.of(lu.id(), lu.code(), lu.nom()))
                .containsExactly(lieu, "CONG-1", "Congélateur 1"));
        assertThat(reponse.production().seuilEcartPourcentage()).isEqualTo(15);
        assertThat(reponse.production().typesRepas().getFirst().libelles()).containsEntry("fr-CA", "Dîner");
        assertThat(reponse.production().productions().getFirst().produite()).isNull();
        assertThat(reponse.production().productions().getFirst().planifiee()).isEqualTo(BigDecimal.TEN);
        assertThat(reponse.congelation().durees().getFirst().code()).isEqualTo("P3M");
        assertThat(reponse.congelation().congelables().getFirst().portions()).isEqualTo(BigDecimal.TWO);
        assertThat(reponse.congelation().auCongelateur().getFirst().nomLieu()).isEqualTo("Congélateur 1");
        assertThat(reponse.denreesLot().getFirst().nom()).isEqualTo("Farine");
    }

    /** Saisie d'un registre (VF-40) : un seul contenu renseigné selon le type, ou aucun. */
    private record Registre(String type, ProductionSynchronisationDemande production, SurplusSynchronisationDemande surplus,
                            CongelationSynchronisationDemande congelation, SortieCongelationSynchronisationDemande sortie,
                            InscriptionLotSynchronisationDemande lot) {

        OperationSynchronisationDemande demande() {
            return new OperationSynchronisationDemande(UUID.randomUUID(), type, SAISIE, null, null, production, surplus, congelation,
                    sortie, lot);
        }
    }

    private static List<String> champsRefuses(LotSynchronisationDemande demande) {
        try {
            SynchronisationMappeur.commande(LOCATAIRE, demande, CHEF);
            return List.of();
        } catch (ValidationEchouee echec) {
            return echec.erreurs().stream().map(erreur -> erreur.champ()).toList();
        }
    }
}
