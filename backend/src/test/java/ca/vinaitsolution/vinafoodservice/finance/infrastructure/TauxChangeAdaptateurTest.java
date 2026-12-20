package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TauxChangeRepository;
import ca.vinaitsolution.vinafoodservice.finance.doublure.TauxChangeContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Le référentiel des taux de change tient le contrat de la doublure sur PostgreSQL réel, sous RLS forcée (VF-44, ADR 0172). */
class TauxChangeAdaptateurTest extends IntegrationPostgres implements TauxChangeContrat {

    @Autowired
    private TauxChangeRepository registre;

    @Autowired
    private TauxChangeLecture lecture;

    @Override
    public TauxChangeRepository registre() {
        return registre;
    }

    @Override
    public TauxChangeLecture lecture() {
        return lecture;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }
}
