package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;
import ca.vinaitsolution.vinafoodservice.finance.doublure.RegistresControlePrixContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Les adaptateurs du contrôle des prix facturés tiennent le même contrat que la doublure, sur PostgreSQL réel et sous RLS. */
class RegistresControlePrixAdaptateurTest extends IntegrationPostgres implements RegistresControlePrixContrat {

    @Autowired
    private FactureRepository factures;

    @Autowired
    private DemandeAjustementRepository demandes;

    @Autowired
    private NumerosDemandeRepository numeros;

    @Autowired
    private ParametresControleRepository parametres;

    @Autowired
    private ControlePrixLecture lecture;

    @Override
    public FactureRepository factures() {
        return factures;
    }

    @Override
    public DemandeAjustementRepository demandes() {
        return demandes;
    }

    @Override
    public NumerosDemandeRepository numeros() {
        return numeros;
    }

    @Override
    public ParametresControleRepository parametres() {
        return parametres;
    }

    @Override
    public ControlePrixLecture lecture() {
        return lecture;
    }
}
