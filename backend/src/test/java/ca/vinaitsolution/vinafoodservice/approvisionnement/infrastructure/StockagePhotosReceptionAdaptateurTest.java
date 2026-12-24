package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.StockagePhotosReceptionContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.stockage.adaptateur.StockagePhotosReceptionAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesFichiersAdaptateur;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

/** Contrat du stockage des photos de non-conformité contre le stockage de binaires en fichiers (VF-91, ADR 0203). */
class StockagePhotosReceptionAdaptateurTest implements StockagePhotosReceptionContrat {

    @TempDir
    private Path repertoire;

    @Override
    public StockagePhotosReception stockage() {
        return new StockagePhotosReceptionAdaptateur(new StockageBinairesFichiersAdaptateur(repertoire));
    }
}
