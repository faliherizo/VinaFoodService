package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.LireParametresAlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.RechercherDenreesAlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.RechercherDenreesAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresAlertesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ParametresAlertesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.VersionAlertesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAlertesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Paramétrage des alertes du tenant (VF-14, EF-47) : réglages par type, niveaux critiques par denrée, version et portée. */
class ParametresAlertesPilotageTest {

    private BancAlertes banc;

    @BeforeEach
    void preparer() {
        banc = new BancAlertes().toutLeTenant();
        banc.denrees.put(banc.farine, new DenreePilotageVue(banc.farine, "Farine tout usage", banc.kg));
    }

    @Test
    void doitLireLesReglagesParDefautALaVersionZero() {
        // Act
        ParametresAlertesVue vue = banc.lire().traiter(new LireParametresAlertesRequete(banc.locataire));

        // Assert
        assertThat(vue.version()).isZero();
        assertThat(vue.reglages()).extracting(ReglageAlerte::type).containsExactly(TypeAlerte.values());
        assertThat(vue.niveaux()).isEmpty();
    }

    @Test
    void doitRemplacerLesReglagesEtLesNiveauxSurLaVersionLue() {
        // Arrange
        RemplacerParametresAlertesCommande commande = commande(VersionAgregat.INITIALE, List.of(reglage("ECART", true, 15)),
                List.of(niveau(Optional.of(banc.farine), Optional.of(banc.camp), "12.5")));

        // Act
        VersionAlertesVue version = banc.remplacer().traiter(commande);

        // Assert
        assertThat(version.version()).isEqualTo(1);
        assertThat(banc.parametres.charger(banc.locataire).orElseThrow().reglage(TypeAlerte.ECART))
                .isEqualTo(new ReglageAlerte(TypeAlerte.ECART, true, 15));
    }

    @Test
    void doitNommerLaDenreeDeChaqueNiveauCritiqueLu() {
        // Arrange
        UUID disparue = UUID.randomUUID();
        banc.parametres.enregistrer(ParametresFixes.avec(banc.locataire, List.of(), Map.of(banc.farine, "20", disparue, "1")),
                VersionAgregat.INITIALE);

        // Act
        ParametresAlertesVue vue = banc.lire().traiter(new LireParametresAlertesRequete(banc.locataire));

        // Assert
        assertThat(vue.version()).isEqualTo(1);
        assertThat(vue.niveaux()).extracting(niveau -> niveau.denree().map(DenreePilotageVue::nom))
                .containsExactlyInAnyOrder(Optional.of("Farine tout usage"), Optional.empty());
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        banc.remplacer().traiter(commande(VersionAgregat.INITIALE, List.of(), List.of()));

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacer().traiter(commande(VersionAgregat.INITIALE, List.of(), List.of())))
                .isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitRefuserQuiNeConfigureLesAlertesQueSurCertainsSites() {
        // Arrange
        banc.limiter("pilotage.alertes.configurer", banc.camp);

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacer().traiter(commande(VersionAgregat.INITIALE, List.of(), List.of())))
                .isInstanceOf(ParametresAlertesHorsPortee.class);
    }

    @Test
    void doitNommerChaqueReglageInvalideParSonRang() {
        // Arrange
        RemplacerParametresAlertesCommande commande = commande(VersionAgregat.INITIALE, List.of(reglage("ECART", true, 10),
                new RemplacerParametresAlertesCommande.ReglageSaisi(Optional.of("METEO"), Optional.empty(), Optional.empty()),
                reglage("SURPLUS", true, 0)), List.of());

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacer().traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs()).isEqualTo(List.of(
                        new ErreurChamp("reglages[1].type", "pilotage.alertes.type-invalide"),
                        new ErreurChamp("reglages[1].actif", ParametresAlertesValidation.ACTIF_REQUIS),
                        new ErreurChamp("reglages[1].seuil", ReglageAlerte.SEUIL_INVALIDE),
                        new ErreurChamp("reglages[2].seuil", ReglageAlerte.SEUIL_INVALIDE)));
    }

    @Test
    void doitNommerChaqueNiveauInvalideParSonRang() {
        // Arrange
        RemplacerParametresAlertesCommande commande = commande(VersionAgregat.INITIALE, List.of(), List.of(
                niveau(Optional.empty(), Optional.empty(), "1"),
                niveau(Optional.of(UUID.randomUUID()), Optional.of(UUID.randomUUID()), "1"),
                new RemplacerParametresAlertesCommande.NiveauSaisi(Optional.of(banc.farine), Optional.empty(), Optional.empty())));

        // Act & Assert
        assertThatThrownBy(() -> banc.remplacer().traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(echec -> ((ValidationEchouee) echec).erreurs()).isEqualTo(List.of(
                        new ErreurChamp("niveaux[0].denreeId", ParametresAlertesValidation.DENREE_REQUISE),
                        new ErreurChamp("niveaux[1].denreeId", ParametresAlertesValidation.DENREE_INCONNUE),
                        new ErreurChamp("niveaux[1].siteId", ParametresAlertesValidation.SITE_INCONNU),
                        new ErreurChamp("niveaux[2].quantite", NiveauCritique.QUANTITE_INVALIDE)));
    }

    @Test
    void doitProposerLesDenreesDontLeNomContientLeTexte() {
        // Arrange
        UUID sucre = UUID.randomUUID();
        banc.denrees.put(sucre, new DenreePilotageVue(sucre, "Sucre granulé", banc.kg));

        // Act
        List<DenreePilotageVue> proposees = banc.rechercher().traiter(new RechercherDenreesAlertesRequete(banc.locataire,
                Optional.of(" FARINE ")));

        // Assert
        assertThat(proposees).extracting(DenreePilotageVue::id).containsExactly(banc.farine);
    }

    @Test
    void doitRefuserUneRechercheTropCourte() {
        // Act & Assert
        assertThatThrownBy(() -> banc.rechercher().traiter(new RechercherDenreesAlertesRequete(banc.locataire, Optional.of(" f "))))
                .isInstanceOf(ValidationEchouee.class).extracting(echec -> ((ValidationEchouee) echec).erreurs())
                .isEqualTo(List.of(new ErreurChamp("texte", RechercherDenreesAlertesGestionnaire.TEXTE_INVALIDE)));
    }

    @Test
    void doitRefuserUneRechercheTropLongue() {
        // Arrange
        RechercherDenreesAlertesRequete longue = new RechercherDenreesAlertesRequete(banc.locataire, Optional.of("x".repeat(101)));

        // Act & Assert
        assertThatThrownBy(() -> banc.rechercher().traiter(longue)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneRechercheSansTexte() {
        // Act & Assert
        assertThatThrownBy(() -> banc.rechercher().traiter(new RechercherDenreesAlertesRequete(banc.locataire, Optional.empty())))
                .isInstanceOf(ValidationEchouee.class);
    }

    private RemplacerParametresAlertesCommande commande(VersionAgregat version, List<RemplacerParametresAlertesCommande.ReglageSaisi> reglages,
                                                        List<RemplacerParametresAlertesCommande.NiveauSaisi> niveaux) {
        return new RemplacerParametresAlertesCommande(banc.locataire, version, new RemplacerParametresAlertesCommande.Saisie(reglages,
                niveaux), BancAlertes.CHEF);
    }

    private static RemplacerParametresAlertesCommande.ReglageSaisi reglage(String type, boolean actif, int seuil) {
        return new RemplacerParametresAlertesCommande.ReglageSaisi(Optional.of(type), Optional.of(actif), Optional.of(seuil));
    }

    private static RemplacerParametresAlertesCommande.NiveauSaisi niveau(Optional<UUID> denree, Optional<UUID> site, String quantite) {
        return new RemplacerParametresAlertesCommande.NiveauSaisi(denree, site, Optional.of(new BigDecimal(quantite)));
    }
}
