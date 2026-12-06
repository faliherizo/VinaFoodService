package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.finance.application.port.ParametresFinanceLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TransfertLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.doublure.RegistresFinanceContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Les adaptateurs JPA du module finance tiennent le même contrat que la doublure, sur PostgreSQL réel et sous RLS. */
class RegistresFinanceAdaptateurTest extends IntegrationPostgres implements RegistresFinanceContrat {

    @Autowired
    private TransfertRepository transferts;

    @Autowired
    private NumerosTransfertRepository numeros;

    @Autowired
    private ParametresFinanceRepository parametres;

    @Autowired
    private TransfertLecture lecture;

    @Autowired
    private ParametresFinanceLecture lectureParametres;

    @Override
    public TransfertRepository transferts() {
        return transferts;
    }

    @Override
    public NumerosTransfertRepository numeros() {
        return numeros;
    }

    @Override
    public ParametresFinanceRepository parametres() {
        return parametres;
    }

    @Override
    public TransfertLecture lecture() {
        return lecture;
    }

    @Override
    public ParametresFinanceLecture lectureParametres() {
        return lectureParametres;
    }
}
