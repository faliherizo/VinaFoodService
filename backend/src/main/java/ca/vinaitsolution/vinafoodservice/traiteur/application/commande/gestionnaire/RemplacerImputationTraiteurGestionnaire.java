package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerImputationTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.LectureImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;

/**
 * Remplace la catégorie budgétaire et les forfaits par personne du tenant sur la version lue (ADR 0040, ADR 0176). Comme les autres
 * paramètres du traiteur, ils restent hors du journal de configuration (ADR 0145) : l'auteur et l'instant de la version courante
 * sont tenus avec eux.
 */
public class RemplacerImputationTraiteurGestionnaire {

    private final ImputationTraiteurRepository imputations;
    private final LectureImputation lecture;
    private final Horloge horloge;

    public RemplacerImputationTraiteurGestionnaire(ImputationTraiteurRepository imputations, LectureImputation lecture, Horloge horloge) {
        this.imputations = imputations;
        this.lecture = lecture;
        this.horloge = horloge;
    }

    public ImputationTraiteurVue traiter(RemplacerImputationTraiteurCommande commande) {
        ImputationTraiteur.Reglages reglages = lecture.lire(commande.locataire(), commande.saisie());
        ImputationTraiteur courante = imputations.charger(commande.locataire())
                .orElseGet(() -> ImputationTraiteur.parDefaut(commande.locataire()));
        courante.remplacer(reglages, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        imputations.enregistrer(courante, commande.versionLue());
        return new ImputationTraiteurVue(reglages.categorie().name(), reglages.forfaits().stream()
                .map(forfait -> new ImputationTraiteurVue.Forfait(forfait.type().valeur(), forfait.montant())).toList(),
                courante.revision().version().numero());
    }
}
