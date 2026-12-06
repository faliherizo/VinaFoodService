package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.DemandeAjustementRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.FactureRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosDemandeRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresControleRepository;

/** La doublure en mémoire tient le contrat des ports du contrôle des prix facturés. */
class ControlePrixMemoireTest implements RegistresControlePrixContrat {

    private final ControlePrixMemoire memoire = new ControlePrixMemoire();

    @Override
    public FactureRepository factures() {
        return memoire;
    }

    @Override
    public DemandeAjustementRepository demandes() {
        return memoire;
    }

    @Override
    public NumerosDemandeRepository numeros() {
        return memoire;
    }

    @Override
    public ParametresControleRepository parametres() {
        return memoire;
    }

    @Override
    public ControlePrixLecture lecture() {
        return memoire;
    }
}
