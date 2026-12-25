package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesSubstituables;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PhotosReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.AvenantRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Nested;

import java.math.BigDecimal;
import java.util.UUID;

/** Les doublures en mémoire du module tiennent les mêmes contrats que les adaptateurs PostgreSQL. */
class ApprovisionnementMemoireTest {

    @Nested
    class Commandes implements CommandeRepositoryContrat {

        private final CommandeRepositoryMemoire memoire = new CommandeRepositoryMemoire();
        private final CommandeFabrique fabrique = new CommandeFabrique();

        @Override
        public CommandeRepository commandes() {
            return memoire;
        }

        @Override
        public CommandeLecture lecture() {
            return memoire;
        }

        @Override
        public CommandeFabrique fabrique() {
            return fabrique;
        }
    }

    @Nested
    class Cycle implements CycleCommandeContrat {

        private final CommandeRepositoryMemoire memoire = new CommandeRepositoryMemoire();
        private final CommandeFabrique fabrique = new CommandeFabrique();

        @Override
        public CommandeRepository commandes() {
            return memoire;
        }

        @Override
        public CommandeLecture lecture() {
            return memoire;
        }

        @Override
        public AvenantRepository avenants() {
            return memoire;
        }

        @Override
        public CommandeFabrique fabrique() {
            return fabrique;
        }
    }

    @Nested
    class Canaux implements CanalFournisseurRepositoryContrat {

        private final CanalFournisseurMemoire memoire = new CanalFournisseurMemoire();

        @Override
        public CanalFournisseurRepository canaux() {
            return memoire;
        }

        @Override
        public CanalFournisseurLecture lecture() {
            return memoire;
        }
    }

    @Nested
    class Numeros implements NumerosCommandeRepositoryContrat {

        private final NumerosCommandeMemoire memoire = new NumerosCommandeMemoire();

        @Override
        public NumerosCommandeRepository numeros() {
            return memoire;
        }
    }

    @Nested
    class Receptions implements ReceptionRepositoryContrat {

        private final ReceptionRepositoryMemoire memoire = new ReceptionRepositoryMemoire();
        private final CommandeRepositoryMemoire commandes = new CommandeRepositoryMemoire();
        private final CommandeFabrique fabrique = new CommandeFabrique();

        @Override
        public ReceptionRepository receptions() {
            return memoire;
        }

        @Override
        public ReceptionLecture lecture() {
            return memoire;
        }

        @Override
        public CommandeRepository commandes() {
            return commandes;
        }

        @Override
        public CommandeFabrique fabrique() {
            return fabrique;
        }
    }

    @Nested
    class ReceptionsCompletes implements ReceptionCompleteRepositoryContrat {

        private final ReceptionRepositoryMemoire memoire = new ReceptionRepositoryMemoire();
        private final CommandeRepositoryMemoire commandes = new CommandeRepositoryMemoire();
        private final CommandeFabrique fabrique = new CommandeFabrique();

        @Override
        public ReceptionRepository receptions() {
            return memoire;
        }

        @Override
        public ReceptionLecture lecture() {
            return memoire;
        }

        @Override
        public PhotosReceptionRepository photos() {
            return memoire;
        }

        @Override
        public PhotosReceptionLecture lecturePhotos() {
            return memoire;
        }

        @Override
        public CommandeRepository commandes() {
            return commandes;
        }

        @Override
        public CommandeFabrique fabrique() {
            return fabrique;
        }
    }

    @Nested
    class StockagePhotos implements StockagePhotosReceptionContrat {

        private final StockagePhotosReceptionMemoire memoire = new StockagePhotosReceptionMemoire();

        @Override
        public StockagePhotosReception stockage() {
            return memoire;
        }
    }

    @Nested
    class Catalogues implements CataloguesReceptionContrat {

        private final LocataireId locataire = new LocataireId(UUID.randomUUID());
        private final CataloguesReceptionMemoire memoire = new CataloguesReceptionMemoire(locataire);
        private final SiteId site = new SiteId(UUID.randomUUID());
        private final SiteId autreSite = new SiteId(UUID.randomUUID());

        @Override
        public LieuxApprovisionnement lieux() {
            return memoire;
        }

        @Override
        public DenreesSubstituables denrees() {
            return memoire;
        }

        @Override
        public LocataireId locataire() {
            return locataire;
        }

        @Override
        public SiteId site() {
            return site;
        }

        @Override
        public SiteId autreSite() {
            return autreSite;
        }

        @Override
        public UUID ranger(SiteId lieu, String code, String nom) {
            return memoire.ranger(lieu, code, nom);
        }

        @Override
        public UUID repertorier(String code, String nom, UUID unite, boolean estActive) {
            return memoire.repertorier(code, nom, unite, estActive);
        }
    }

    @Nested
    class Stocks implements StocksDisponiblesContrat {

        private final StocksDisponiblesMemoire memoire = new StocksDisponiblesMemoire();
        private final LocataireId locataire = new LocataireId(UUID.randomUUID());
        private final SiteId site = new SiteId(UUID.randomUUID());

        @Override
        public StocksDisponibles stocks() {
            return memoire;
        }

        @Override
        public LocataireId locataire() {
            return locataire;
        }

        @Override
        public SiteId site() {
            return site;
        }

        @Override
        public DenreeId poulet() {
            return CommandeFabrique.POULET;
        }

        @Override
        public DenreeId lait() {
            return CommandeFabrique.LAIT;
        }

        @Override
        public void mouvoir(SiteId lieu, DenreeId denree, String quantite) {
            memoire.mouvoir(locataire, lieu, denree, new BigDecimal(quantite));
        }
    }
}
