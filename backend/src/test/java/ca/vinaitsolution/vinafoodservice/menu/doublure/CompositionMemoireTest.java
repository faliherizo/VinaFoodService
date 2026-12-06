package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import org.junit.jupiter.api.Nested;

/** Les doublures de la composition des menus respectent les mêmes contrats que les adaptateurs JPA (VF-08). */
class CompositionMemoireTest {

    @Nested
    class Cycles implements CompositionCyclesContrat {

        private final CycleMenusRepositoryMemoire memoire = new CycleMenusRepositoryMemoire();

        @Override
        public CycleMenusRepository cycles() {
            return memoire;
        }

        @Override
        public HistoriqueMenusLecture historique() {
            return memoire;
        }
    }

    @Nested
    class Regles implements RegleCompositionRepositoryContrat {

        private final RegleCompositionRepositoryMemoire memoire = new RegleCompositionRepositoryMemoire();

        @Override
        public RegleCompositionRepository regles() {
            return memoire;
        }

        @Override
        public ReglesLecture lecture() {
            return memoire;
        }
    }

    @Nested
    class Classements implements ClassementMetsRepositoryContrat {

        private final ClassementMetsRepositoryMemoire memoire = new ClassementMetsRepositoryMemoire();

        @Override
        public ClassementMetsRepository classements() {
            return memoire;
        }

        @Override
        public ClassementsLecture lecture() {
            return memoire;
        }
    }
}
