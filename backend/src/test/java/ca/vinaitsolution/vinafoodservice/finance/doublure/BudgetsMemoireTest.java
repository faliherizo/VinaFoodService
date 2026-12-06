package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;

/** La doublure en mémoire tient le contrat des ports des budgets (VF-22). */
class BudgetsMemoireTest implements RegistresBudgetsContrat {

    private final ControlePrixMemoire factures = new ControlePrixMemoire();
    private final BudgetsMemoire memoire = new BudgetsMemoire(factures);

    @Override
    public BudgetRepository budgets() {
        return memoire;
    }

    @Override
    public JournalRepository journal() {
        return memoire;
    }

    @Override
    public ParametresBudgetRepository parametres() {
        return memoire;
    }

    @Override
    public PrevisionnelRepository previsionnels() {
        return memoire;
    }

    @Override
    public BudgetsLecture lectureBudgets() {
        return memoire;
    }

    @Override
    public EcrituresLecture lectureEcritures() {
        return memoire;
    }

    @Override
    public FactureRepository factures() {
        return factures;
    }
}
