package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetImporteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureImporteeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementImporteVue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cible comptable d'essai (VF-27) : consigne ce qu'elle reçoit ; une référence déjà connue rend faux, une référence refusée lève le
 * refus programmé.
 */
public class CibleComptableEssai implements CibleComptable {

    private final List<Object> recus = new ArrayList<>();
    private final Map<String, ExceptionMetier> refus = new HashMap<>();
    private Set<String> connues = Set.of();

    public void connaitre(String... references) {
        connues = Set.of(references);
    }

    public void refuser(String reference, ExceptionMetier exception) {
        refus.put(reference, exception);
    }

    public List<Object> recus() {
        return List.copyOf(recus);
    }

    @Override
    public boolean importerBudget(LocataireId locataire, BudgetImporteVue budget) {
        return recevoir(budget.reference(), budget);
    }

    @Override
    public boolean importerFacture(LocataireId locataire, FactureImporteeVue facture) {
        return recevoir(facture.piece().numero(), facture);
    }

    @Override
    public boolean importerPaiement(LocataireId locataire, PaiementImporteVue paiement) {
        return recevoir(paiement.reference(), paiement);
    }

    private boolean recevoir(String reference, Object recu) {
        if (reference != null && refus.containsKey(reference)) {
            throw refus.get(reference);
        }
        recus.add(recu);
        return reference == null || !connues.contains(reference);
    }
}
