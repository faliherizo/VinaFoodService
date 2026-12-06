package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import org.junit.jupiter.api.Nested;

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
}
