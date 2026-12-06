package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;

/** La doublure en mémoire tient le contrat des ports du module finance. */
class FinanceMemoireTest implements RegistresFinanceContrat {

    private final FinanceMemoire memoire = new FinanceMemoire();

    @Override
    public TransfertRepository transferts() {
        return memoire;
    }

    @Override
    public NumerosTransfertRepository numeros() {
        return memoire;
    }

    @Override
    public ParametresFinanceRepository parametres() {
        return memoire;
    }

    @Override
    public TransfertLecture lecture() {
        return memoire;
    }

    @Override
    public ParametresFinanceLecture lectureParametres() {
        return memoire;
    }
}
