package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.LigneComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.comptage;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Contrat du port d'écriture des prises, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface PriseInventaireRepositoryContrat {

    PriseInventaireRepository prises();

    @Test
    default void doitRelireUnePriseEnCoursAvecSesLignesDansSonTenant() {
        // Arrange
        DenreeId farine = InventaireFabrique.denree();
        PriseInventaire prise = InventaireFabrique.prise(InventaireFabrique.locataire(), InventaireFabrique.site(), List.of(farine));
        prises().ajouter(prise);

        // Act
        Optional<PriseInventaire> relue = prises().charger(prise.locataire(), prise.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().isEqualTo(prise);
    }

    @Test
    default void doitIgnorerUnePriseDUnAutreTenant() {
        // Arrange
        PriseInventaire prise = InventaireFabrique.prise(InventaireFabrique.locataire(), InventaireFabrique.site(),
                List.of(InventaireFabrique.denree()));
        prises().ajouter(prise);

        // Act
        Optional<PriseInventaire> autreTenant = prises().charger(InventaireFabrique.locataire(), prise.id());

        // Assert
        assertThat(autreTenant).isEmpty();
    }

    @Test
    default void doitRefuserUneSecondePriseEnCoursSurLeMemeSite() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        SiteId site = InventaireFabrique.site();
        prises().ajouter(InventaireFabrique.prise(locataire, site, List.of()));
        PriseInventaire seconde = InventaireFabrique.prise(locataire, site, List.of());

        // Act & Assert
        assertThatThrownBy(() -> prises().ajouter(seconde)).isInstanceOf(PriseDejaEnCours.class);
    }

    @Test
    default void doitAccepterUnePriseEnCoursSurUnAutreSite() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        prises().ajouter(InventaireFabrique.prise(locataire, InventaireFabrique.site(), List.of()));
        PriseInventaire autreSite = InventaireFabrique.prise(locataire, InventaireFabrique.site(), List.of());

        // Act
        prises().ajouter(autreSite);

        // Assert
        assertThat(prises().charger(locataire, autreSite.id())).isPresent();
    }

    @Test
    default void doitEnregistrerLeCompteDUneLigneEtDUneDenreeHorsListe() {
        // Arrange
        DenreeId farine = InventaireFabrique.denree();
        DenreeId sucre = InventaireFabrique.denree();
        PriseInventaire prise = InventaireFabrique.prise(InventaireFabrique.locataire(), InventaireFabrique.site(), List.of(farine));
        prises().ajouter(prise);
        PriseInventaire comptee = prise.compter(farine, new Ecart(q("12.5"), q("20")), SeuilEcart.PAR_DEFAUT, comptage("12.5", false))
                .compter(sucre, new Ecart(q("1"), q("1")), SeuilEcart.PAR_DEFAUT, comptage("1", false));

        prises().enregistrerLigne(comptee, farine);

        // Act
        prises().enregistrerLigne(comptee, sucre);

        // Assert
        PriseInventaire relue = prises().charger(prise.locataire(), prise.id()).orElseThrow();
        assertThat(relue.lignes()).containsOnlyKeys(farine, sucre);
        assertThat(relue.aConfirmer()).isEqualTo(1);
        assertThat(relue.ligne(farine).flatMap(LigneComptage::comptage)).get()
                .satisfies(compte -> assertThat(compte.quantite()).isEqualByComparingTo("12.5"));
    }

    @Test
    default void doitTerminerUneFoisEtFigerLesEcarts() {
        // Arrange
        DenreeId farine = InventaireFabrique.denree();
        PriseInventaire prise = InventaireFabrique.prise(InventaireFabrique.locataire(), InventaireFabrique.site(), List.of(farine));
        prises().ajouter(prise);
        PriseInventaire comptee = prise.compter(farine, new Ecart(q("19.5"), q("20")), SeuilEcart.PAR_DEFAUT, comptage("19.5", false));
        prises().enregistrerLigne(comptee, farine);
        PriseInventaire terminee = comptee.terminer(LE);

        // Act
        prises().enregistrerTerminaison(terminee);

        // Assert
        PriseInventaire relue = prises().charger(prise.locataire(), prise.id()).orElseThrow();
        assertThat(relue.etat()).isEqualTo(EtatPrise.TERMINEE);
        assertThat(relue.termineeLe()).contains(LE);
        assertThat(relue.regularisations().get(farine)).isEqualByComparingTo("-0.5");
        assertThatThrownBy(() -> prises().enregistrerTerminaison(terminee)).isInstanceOf(PriseTerminee.class);
    }
}
