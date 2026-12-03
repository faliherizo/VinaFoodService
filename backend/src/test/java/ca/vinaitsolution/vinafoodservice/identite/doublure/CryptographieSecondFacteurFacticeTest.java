package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ChiffrementSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurCodeQr;
import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;

/** La doublure de la cryptographie du second facteur respecte le contrat de ses ports (LSP). */
class CryptographieSecondFacteurFacticeTest implements SecondFacteurCryptographieContrat {

    private final CryptographieSecondFacteurFactice factice = new CryptographieSecondFacteurFactice();

    @Override
    public ChiffrementSecondFacteur chiffrement() {
        return factice;
    }

    @Override
    public CalculTotp totp() {
        return factice;
    }

    @Override
    public GenerateurSecondFacteur generateur() {
        return factice;
    }

    @Override
    public GenerateurCodeQr qr() {
        return factice;
    }
}
