package ca.vinaitsolution.vinafoodservice.commun.infrastructure.diffusion;

import ca.vinaitsolution.vinafoodservice.support.TransactionsMemoire;
import org.springframework.transaction.support.TransactionTemplate;

/** La doublure en mémoire tient le contrat de la diffusion entre instances (ADR 0194). */
class DiffusionEntreInstancesMemoireTest implements DiffusionEntreInstancesContrat {

    private final DiffusionEntreInstancesMemoire.Support support = new DiffusionEntreInstancesMemoire.Support();

    @Override
    public DiffusionEntreInstances instance() {
        return new DiffusionEntreInstancesMemoire(support);
    }

    @Override
    public TransactionTemplate transaction() {
        return new TransactionTemplate(new TransactionsMemoire());
    }
}
