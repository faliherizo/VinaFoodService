package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.OptionsRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CibleRepriseContrat;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.fichier.adaptateur.LectureFichiersTabulairesAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ChargerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.FichiersListePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ListePrixRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ParametresTarificationRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.PorteeTarificationFixe;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.SerialisationChargementsMemoire;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur.FichiersListePrixAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur.ReprisePrixAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Reprise des prix (VF-29, EF-59) : contrat de la cible et contrôles propres à la tarification, sur doublures. Un prix chargé
 * devient le prix en vigueur des doublures, pour qu'un rejeu le dise déjà présent.
 */
class ReprisePrixTest implements CibleRepriseContrat {

    private static final String JOUR = TarificationFabrique.AUJOURDHUI.toString();
    private static final String FOURNISSEUR = ReferencesTarificationFixes.DISTRIBUTION_NORD.code();

    private final LocataireId locataire = TarificationFabrique.locataire();
    private final CatalogueTarificationFixe catalogue = new CatalogueTarificationFixe();
    private final List<byte[]> charges = new ArrayList<>();
    private final ChargerListePrixGestionnaire.Sources sources = new ChargerListePrixGestionnaire.Sources(fichiers(),
            new ReferencesTarificationFixes(), catalogue, catalogue);
    private final HorlogeReglable horloge = new HorlogeReglable(TarificationFabrique.INSTANT);
    private final ReprisePrixAdaptateur cible = new ReprisePrixAdaptateur(sources, new ChargerListePrixGestionnaire(
            PorteeTarificationFixe.ouverteA(PermissionTarification.CHARGER), sources, new ChargerListePrixGestionnaire.Ecriture(
            new ListePrixRepositoryMemoire(), new ParametresTarificationRepositoryMemoire(), UUID::randomUUID, horloge),
            new SerialisationChargementsMemoire()), horloge);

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
        return List.of(ligne(2, FOURNISSEUR, "DN-1", "4,50", JOUR), ligne(3, FOURNISSEUR.toLowerCase(), "DN-2", "12", JOUR));
    }

    @Test
    void doitRapporterChaqueChampFautifSurSaColonne() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, "INCONNU", "DN-1", "abc", "01/12/2026"),
                ligne(3, FOURNISSEUR, "ZZ-9", "4", "2020-01-01"));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.getFirst().erreurs()).containsExactly(
                ErreurRepriseVue.surLaColonne("fournisseur", "tarification.liste.fournisseur-inconnu"),
                ErreurRepriseVue.surLaColonne("prix", "tarification.ligne.prix-invalide"),
                ErreurRepriseVue.surLaColonne("en_vigueur_le", "integration.reprise.date-invalide"));
        assertThat(verdicts.get(1).erreurs()).containsExactly(
                ErreurRepriseVue.surLaColonne("en_vigueur_le", "tarification.liste.date-hors-bornes"),
                ErreurRepriseVue.surLaColonne("code_produit", "tarification.ligne.article-inconnu"));
    }

    @Test
    void doitRejeterUnPrixRepeteDansLeFichier() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, FOURNISSEUR, "DN-1", "4", JOUR), ligne(3, FOURNISSEUR, "DN-1", "5", JOUR));

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignes, OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts.get(1).erreurs()).containsExactly(ErreurRepriseVue.surLaColonne("code_produit", "integration.reprise.doublon"));
    }

    @Test
    void doitDireDejaPresentUnPrixEgalAuPrixEnVigueurMaisPasUnPrixDifferent() {
        // Arrange
        catalogue.enVigueur(CatalogueTarificationFixe.DN_1, "4.5");
        catalogue.enVigueur(CatalogueTarificationFixe.DN_2, "11");

        // Act
        List<VerdictRepriseVue> verdicts = cible.valider(locataire, lignesValides(), OptionsRepriseVue.AUCUNE);

        // Assert
        assertThat(verdicts).extracting(VerdictRepriseVue::statut).containsExactly(VerdictRepriseVue.Statut.INCHANGEE,
                VerdictRepriseVue.Statut.A_APPLIQUER);
    }

    @Test
    void doitChargerUneListeParFournisseurEtParDate() {
        // Arrange
        List<LigneRepriseVue> lignes = List.of(ligne(2, FOURNISSEUR, "DN-1", "4", JOUR), ligne(3, FOURNISSEUR, "DN-2", "5", JOUR),
                ligne(4, FOURNISSEUR, "DN-3", "6", TarificationFabrique.AUJOURDHUI.minusDays(1).toString()));

        // Act
        cible.appliquer(locataire, lignes, OptionsRepriseVue.AUCUNE, TarificationFabrique.AUTEUR);

        // Assert
        assertThat(charges).hasSize(2);
    }

    private FichiersListePrix fichiers() {
        FichiersListePrix lecture = new FichiersListePrixAdaptateur(new LectureFichiersTabulairesAdaptateur());
        return contenu -> {
            charges.add(contenu);
            List<LigneSaisie> lignes = lecture.lire(contenu);
            lignes.forEach(ligne -> Stream.of(CatalogueTarificationFixe.DN_1, CatalogueTarificationFixe.DN_2, CatalogueTarificationFixe.DN_3)
                    .filter(article -> article.codeProduit().equals(ligne.codeProduit()))
                    .forEach(article -> catalogue.enVigueur(article, ligne.prix())));
            return lignes;
        };
    }

    /** Valeurs dans l'ordre du gabarit : fournisseur, code_produit, prix, en_vigueur_le. */
    private static LigneRepriseVue ligne(int numero, String... valeurs) {
        return new LigneRepriseVue(numero, Map.of("fournisseur", valeurs[0], "code_produit", valeurs[1], "prix", valeurs[2],
                "en_vigueur_le", valeurs[3]));
    }
}
