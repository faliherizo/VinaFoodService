package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Connecteur d'un fournisseur et hôtes autorisés du tenant (VF-28, ADR 0157) : réglage cohérent, hôte autorisé, version suivante. */
class ConnecteurTest {

    private static final CodeProtocole REST = new CodeProtocole("rest-json");

    @Test
    void doitReglerUnConnecteurSurLaVersionSuivanteAvecSonAuteur() {
        // Act
        Connecteur connecteur = EchangesFabrique.connecteur("rest-json", Capacite.PRIX, Capacite.BONS);

        // Assert
        assertThat(List.of(connecteur.revision().version(), connecteur.revision().auteur().orElseThrow(), connecteur.revision().le()))
                .containsExactly(new VersionAgregat(1), EchangesFabrique.AUTEUR, EchangesFabrique.LE);
    }

    @Test
    void doitRefuserUneAdresseHorsDesHotesAutorises() {
        // Arrange
        Connecteur.Parametres parametres = EchangesFabrique.parametres("rest-json", Set.of(Capacite.PRIX));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Connecteur.Reglage(parametres, HotesAutorises.AUCUN))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly(HotesAutorises.NON_AUTORISE));
    }

    @Test
    void doitReglerSansAdresseUneStrategieSansReseau() {
        // Arrange
        Connecteur.Parametres parametres = new Connecteur.Parametres(new CodeProtocole("demonstration"), Optional.empty(),
                Optional.empty(), Set.of(Capacite.PRIX), new FrequenceTirage(24), true);

        // Act
        Connecteur connecteur = Connecteur.regler(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(),
                new Connecteur.Reglage(parametres, HotesAutorises.AUCUN), EchangesFabrique.modification(0));

        // Assert
        assertThat(connecteur.parametres().adresse()).isEmpty();
    }

    @Test
    void doitExigerAuMoinsUneCapacite() {
        // Arrange
        Set<Capacite> aucune = EnumSet.noneOf(Capacite.class);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Connecteur.Parametres(REST, Optional.empty(),
                Optional.empty(), aucune, FrequenceTirage.A_LA_DEMANDE, true))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly(Connecteur.CAPACITES_VIDES));
    }

    @Test
    void doitExigerDesCapacites() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Connecteur.Parametres(REST, Optional.empty(),
                Optional.empty(), null, FrequenceTirage.A_LA_DEMANDE, true));
    }

    @Test
    void doitExigerUnSecretPourRecevoirDesAvis() {
        // Arrange
        Set<Capacite> avis = Set.of(Capacite.AVIS);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Connecteur.Parametres(REST, Optional.empty(),
                Optional.empty(), avis, FrequenceTirage.A_LA_DEMANDE, true))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly(Connecteur.SECRET_REQUIS));
    }

    @Test
    void doitExigerLeTirageDesPrixPourUneFrequence() {
        // Arrange
        Set<Capacite> bons = Set.of(Capacite.BONS);
        FrequenceTirage quotidienne = new FrequenceTirage(24);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Connecteur.Parametres(REST, Optional.empty(),
                Optional.empty(), bons, quotidienne, true))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly(Connecteur.FREQUENCE_SANS_PRIX));
    }

    @Test
    void doitAdmettreLesAvisAvecUnSecret() {
        // Act
        Connecteur.Parametres parametres = new Connecteur.Parametres(REST, Optional.of(new AdresseConnecteur(EchangesFabrique.ADRESSE)),
                Optional.of(new ReferenceSecret("avis")), Set.of(Capacite.AVIS, Capacite.BONS), FrequenceTirage.A_LA_DEMANDE, true);

        // Assert
        assertThat(parametres.capacites()).containsExactlyInAnyOrder(Capacite.AVIS, Capacite.BONS);
    }

    @Test
    void doitNAssurerQueSesCapacitesEtSeulementActif() {
        // Arrange
        Connecteur actif = EchangesFabrique.connecteur("rest-json", Capacite.PRIX);
        Connecteur inactif = new Connecteur(actif.locataire(), actif.fournisseur(), new Connecteur.Parametres(REST,
                actif.parametres().adresse(), actif.parametres().secret(), Set.of(Capacite.PRIX), FrequenceTirage.A_LA_DEMANDE, false),
                actif.revision());

        // Act
        List<Boolean> assures = List.of(actif.assure(Capacite.PRIX), actif.assure(Capacite.BONS), inactif.assure(Capacite.PRIX));

        // Assert
        assertThat(assures).containsExactly(true, false, false);
    }

    @Test
    void doitPartirDUneListeDHotesVideEnVersionZero() {
        // Act
        ListeHotesAutorises liste = ListeHotesAutorises.vide(EchangesFabrique.locataire());

        // Assert
        assertThat(List.of(liste.hotes(), liste.revision().version(), liste.revision().le()))
                .containsExactly(HotesAutorises.AUCUN, VersionAgregat.INITIALE, Instant.EPOCH);
    }

    @Test
    void doitRemplacerLesHotesSurLaVersionLue() {
        // Arrange
        ListeHotesAutorises liste = ListeHotesAutorises.vide(EchangesFabrique.locataire());

        // Act
        ListeHotesAutorises remplacee = liste.remplacer(EchangesFabrique.hotes(), EchangesFabrique.modification(0));

        // Assert
        assertThat(List.of(remplacee.hotes(), remplacee.revision().version()))
                .containsExactly(EchangesFabrique.hotes(), new VersionAgregat(1));
    }
}
