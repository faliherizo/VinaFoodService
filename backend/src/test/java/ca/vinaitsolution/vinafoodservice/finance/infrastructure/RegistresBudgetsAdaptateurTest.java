package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.doublure.RegistresBudgetsContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Les adaptateurs PostgreSQL des budgets tiennent le même contrat que la doublure, sur PostgreSQL réel et sous RLS (VF-22). */
class RegistresBudgetsAdaptateurTest extends IntegrationPostgres implements RegistresBudgetsContrat {

    @Autowired
    private BudgetRepository budgets;

    @Autowired
    private JournalRepository journal;

    @Autowired
    private ParametresBudgetRepository parametres;

    @Autowired
    private PrevisionnelRepository previsionnels;

    @Autowired
    private BudgetsLecture lectureBudgets;

    @Autowired
    private EcrituresLecture lectureEcritures;

    @Autowired
    private FactureRepository factures;

    @Override
    public BudgetRepository budgets() {
        return budgets;
    }

    @Override
    public JournalRepository journal() {
        return journal;
    }

    @Override
    public ParametresBudgetRepository parametres() {
        return parametres;
    }

    @Override
    public PrevisionnelRepository previsionnels() {
        return previsionnels;
    }

    @Override
    public BudgetsLecture lectureBudgets() {
        return lectureBudgets;
    }

    @Override
    public EcrituresLecture lectureEcritures() {
        return lectureEcritures;
    }

    @Override
    public FactureRepository factures() {
        return factures;
    }
}
