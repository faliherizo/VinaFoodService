package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandesPubliees;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.CompositionTableauPubliee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DevisePilotage;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.CompositionTableauPublieeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.InventairesPublies;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.EtatInventairePublieVue;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CyclesPublies;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Lectures publiées pour les tableaux de bord (VF-25) sur PostgreSQL réel : bornes, lectures vides, valeurs par défaut. */
class PublicationsTableauDeBordAdaptateursTest extends IntegrationPostgres {

    private static final Set<UUID> TROP_DE_SITES = Stream.generate(UUID::randomUUID).limit(201).collect(Collectors.toSet());

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private CommandesPubliees commandes;
    @Autowired
    private CyclesPublies cycles;
    @Autowired
    private InventairesPublies inventaires;
    @Autowired
    private CompositionTableauPubliee composition;
    @Autowired
    private DevisePilotage devise;

    @Test
    void doitRefuserPlusDeDeuxCentsSitesDeCommandesPlutotQueTronquer() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> commandes.decomptes(locataire, TROP_DE_SITES, LocalDate.now()));
    }

    @Test
    void doitRefuserPlusDeDeuxCentsSitesDeCyclesPlutotQueTronquer() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> cycles.enValidation(locataire, TROP_DE_SITES));
    }

    @Test
    void doitRefuserPlusDeDeuxCentsSitesDInventairePlutotQueTronquer() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> inventaires.etats(locataire, TROP_DE_SITES));
    }

    @Test
    void doitNeRienLireSansSite() {
        // Act
        List<?> decomptes = commandes.decomptes(locataire, Set.of(), LocalDate.now());

        // Assert
        assertThat(decomptes).isEmpty();
        assertThat(cycles.enValidation(locataire, Set.of())).isEmpty();
    }

    @Test
    void doitValoirZeroPourUnSiteSansMouvement() {
        // Arrange
        UUID site = UUID.randomUUID();

        // Act
        List<EtatInventairePublieVue> etats = inventaires.etats(locataire, Set.of(site));

        // Assert
        assertThat(etats).containsExactly(new EtatInventairePublieVue(site, BigDecimal.ZERO, 0, 0, 0));
        assertThat(commandes.decomptes(locataire, Set.of(site), LocalDate.now())).isEmpty();
    }

    @Test
    void doitPublierLaCompositionParDefautSansEnregistrement() {
        // Act
        CompositionTableauPublieeVue publiee = composition.composition(locataire, new Acteur("personne-sans-compte"));

        // Assert
        assertThat(publiee.profil()).isEmpty();
        assertThat(publiee.indicateurs()).hasSize(9).startsWith("COUTS_SERVIS", "PRESENCES_PREVUES").endsWith("ALERTES");
    }

    @Test
    void doitPublierLaDeviseDeTenueParDefautDUnTenantSansParametres() {
        // Act
        String lue = devise.devise(locataire);

        // Assert
        assertThat(lue).isEqualTo("CAD");
    }
}
