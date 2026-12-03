package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.PrefactureLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.TaxeLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.PrefactureRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.TaxeRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.FacturationContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des taxes et des préfactures contre PostgreSQL, en portée plateforme (ADR 0021). */
class FacturationRepositoryAdaptateurTest extends IntegrationPostgres implements FacturationContrat {

    @Autowired
    private TaxeRepository taxes;

    @Autowired
    private TaxeLecture lectureTaxes;

    @Autowired
    private PrefactureRepository prefactures;

    @Autowired
    private PrefactureLecture lecturePrefactures;

    @Override
    public TaxeRepository taxes() {
        return taxes;
    }

    @Override
    public TaxeLecture lectureTaxes() {
        return lectureTaxes;
    }

    @Override
    public PrefactureRepository prefactures() {
        return prefactures;
    }

    @Override
    public PrefactureLecture lecturePrefactures() {
        return lecturePrefactures;
    }
}
