package ca.vinaitsolution.vinafoodservice.recette.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.recette.application.port.VariantesServies;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DemandeVarianteVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.GabaritActifVue;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.VarianteServieVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.doublure.DenreesNommees;
import ca.vinaitsolution.vinafoodservice.recette.doublure.VariantesServiesContrat;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur.RecetteRepositoryAdaptateur;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur.VariantesServiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Contrat du port publié des variantes servies contre PostgreSQL (RLS forcée : un autre tenant ne lit rien) ; les noms des denrées
 * viennent d'une doublure (le catalogue réel est prouvé par {@code DenreesRecetteAdaptateurTest}) ; l'adaptateur est lu dans une
 * transaction en lecture seule, comme son mandataire Spring.
 */
class VariantesServiesAdaptateurTest extends IntegrationPostgres implements VariantesServiesContrat {

    private final DenreesNommees denrees = new DenreesNommees();

    @Autowired
    private RecetteRepository recettes;

    @Autowired
    private RecetteRepositoryAdaptateur.Depots depots;

    @Autowired
    private EntityManager entites;

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private PlatformTransactionManager transactions;

    @Override
    public RecetteRepository recettes() {
        return recettes;
    }

    @Override
    public VariantesServies variantes() {
        VariantesServiesAdaptateur adaptateur = new VariantesServiesAdaptateur(depots, entites, portee, denrees);
        TransactionTemplate lecture = new TransactionTemplate(transactions);
        lecture.setReadOnly(true);
        return new VariantesServies() {
            @Override
            public Map<UUID, GabaritActifVue> gabarits(LocataireId locataire, Set<UUID> ids) {
                return lecture.execute(statut -> adaptateur.gabarits(locataire, ids));
            }

            @Override
            public List<VarianteServieVue> variantes(LocataireId locataire, List<DemandeVarianteVue> demandes) {
                return lecture.execute(statut -> adaptateur.variantes(locataire, demandes));
            }
        };
    }

    @Override
    public DenreesNommees denrees() {
        return denrees;
    }
}
