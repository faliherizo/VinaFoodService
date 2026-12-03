package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.LimiteDebit;

class LimiteDebitCompteeTest implements LimiteDebitContrat {

    private final LimiteDebitComptee limite = new LimiteDebitComptee(MAXIMUM_DU_CONTRAT);

    @Override
    public LimiteDebit limite() {
        return limite;
    }
}
