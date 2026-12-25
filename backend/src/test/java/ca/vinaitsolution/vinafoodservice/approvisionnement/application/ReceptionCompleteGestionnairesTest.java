package ca.vinaitsolution.vinafoodservice.approvisionnement.application;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AjouterPhotoConstatCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.AjouterPhotoConstatGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.PhotosEssai;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.StockagePhotosReceptionMemoire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ReceptionIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Photo de non-conformité côté application (VF-91, ADR 0203) : la portée est vérifiée avant toute lecture des octets ; le binaire
 * déposé est retiré si l'inscription de la photo échoue (plafond ou attestation concurrents), aucun binaire orphelin ne reste.
 */
class ReceptionCompleteGestionnairesTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final UUID PHOTO = UUID.randomUUID();

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ReceptionRepositoryMemoire receptions = new ReceptionRepositoryMemoire();
    private final StockagePhotosReceptionMemoire stockage = new StockagePhotosReceptionMemoire();

    /** Réception en cours dont le lait est constaté non conforme. */
    private Reception nonConforme() {
        Reception reception = new ReceptionFabrique().commencer(new ReceptionFabrique().envoyee(locataire));
        receptions.ajouter(reception);
        reception.constater(CommandeFabrique.LAIT, ReceptionFabrique.nonConforme("1", "1"), ReceptionFabrique.par(0));
        receptions.enregistrer(reception, VersionAgregat.INITIALE);
        return reception;
    }

    private AjouterPhotoConstatGestionnaire gestionnaire(PorteeUtilisateur portee, PhotosReceptionRepository inscrites) {
        return new AjouterPhotoConstatGestionnaire(new AccesReceptions(receptions, portee),
                new AjouterPhotoConstatGestionnaire.Photos(inscrites, stockage),
                new AjouterPhotoConstatGestionnaire.Services(new HorlogeReglable(ReceptionFabrique.RECUE), () -> PHOTO));
    }

    private AjouterPhotoConstatCommande commande(Reception reception, byte[] octets) {
        return new AjouterPhotoConstatCommande(new AjouterPhotoConstatCommande.Article(locataire, reception.entete().origine().commande(),
                CommandeFabrique.LAIT), octets, CommandeFabrique.CHEF);
    }

    /** Inscription refusée par la base (plafond ou attestation concurrents). */
    private static final class InscriptionRefusee implements PhotosReceptionRepository {

        @Override
        public int nombre(LocataireId locataire, ReceptionId reception, DenreeId denree) {
            return 0;
        }

        @Override
        public void ajouter(PhotoNonConformite photo) {
            throw new IllegalStateException("plafond atteint entre-temps");
        }
    }

    @Test
    void doitDeposerLeBinaireNettoyeEtInscrireLaPhoto() {
        // Arrange
        Reception reception = nonConforme();

        // Act
        UUID photo = gestionnaire(TOUT_LE_TENANT, receptions).traiter(commande(reception, PhotosEssai.png()));

        // Assert
        assertThat(photo).isEqualTo(PHOTO);
        assertThat(receptions.nombre(locataire, reception.id(), CommandeFabrique.LAIT)).isOne();
        assertThat(stockage.lire(new BinairePhotoVue(locataire.valeur(), reception.id().valeur(), PHOTO, "image/png")))
                .hasValueSatisfying(octets -> assertThat(octets).isEqualTo(PhotosEssai.png()));
    }

    @Test
    void doitRetirerLeBinaireQuandLInscriptionEchoue() {
        // Arrange
        Reception reception = nonConforme();
        AjouterPhotoConstatGestionnaire refuse = gestionnaire(TOUT_LE_TENANT, new InscriptionRefusee());
        AjouterPhotoConstatCommande commande = commande(reception, PhotosEssai.png());

        // Act
        Throwable echec = catchThrowable(() -> refuse.traiter(commande));

        // Assert
        assertThat(echec).isInstanceOf(IllegalStateException.class);
        assertThat(stockage.lire(new BinairePhotoVue(locataire.valeur(), reception.id().valeur(), PHOTO, "image/png"))).isEmpty();
    }

    @Test
    void doitRefuserHorsPorteeAvantDeLireLesOctets() {
        // Arrange
        // des octets vides seraient refusés (400) s'ils étaient lus.
        Reception reception = nonConforme();
        AjouterPhotoConstatGestionnaire horsPortee = gestionnaire(AUCUN_SITE, receptions);
        AjouterPhotoConstatCommande commande = commande(reception, new byte[0]);

        // Act & Assert
        assertThatThrownBy(() -> horsPortee.traiter(commande)).isInstanceOf(ReceptionIntrouvable.class);
    }
}
