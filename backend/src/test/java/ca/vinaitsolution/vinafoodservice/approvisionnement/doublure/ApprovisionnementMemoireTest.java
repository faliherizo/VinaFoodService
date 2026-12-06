package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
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
