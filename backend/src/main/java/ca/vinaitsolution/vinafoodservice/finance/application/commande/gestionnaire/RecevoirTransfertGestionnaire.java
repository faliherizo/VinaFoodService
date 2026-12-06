package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.RecevoirTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AccesTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ValorisationTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ChargeInterne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ChargeInterneInscrite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Reçoit un transfert au site bénéficiaire (VF-23, EF-54 ; ADR 0134) : le bénéficiaire confirme les quantités et motive un écart ;
 * dans la même unité de travail, l'entrée à son inventaire (denrées, au coût de l'expédition, sous le verrou de son site) et la
 * charge interne de ce qui a été reçu sont inscrites avec le transfert, ou rien ne l'est. La charge inscrite publie
 * {@link ChargeInterneInscrite}, que les budgets imputent hors de cette transaction (VF-22, ADR 0160).
 */
public class RecevoirTransfertGestionnaire {

    private final AccesTransferts acces;
    private final ValorisationTransferts valorisation;
    private final Services services;

    /** Horloge, unité de travail, identifiants et publication des événements. */
    public record Services(Horloge horloge, UniteDeTravailFinance unite, GenerateurIdentifiant identifiants,
                           PublicateurEvenements evenements) {
    }

    public RecevoirTransfertGestionnaire(AccesTransferts acces, ValorisationTransferts valorisation, Services services) {
        this.acces = acces;
        this.valorisation = valorisation;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(RecevoirTransfertCommande commande) {
        TransfertIntersite transfert = acces.exiger(commande.locataire(), commande.transfert(), PermissionFinance.TRANSFERER,
                Itineraire::beneficiaire);
        TransfertIntersite.ReceptionSaisie saisie = saisie(commande.reception());
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant());
        ChargeInterne charge = transfert.recevoir(saisie, modification, new ChargeInterneId(services.identifiants().nouveau()));
        Acte acte = new Acte(modification.auteur(), modification.le());
        return services.unite().executer(() -> {
            valorisation.entrer(transfert, acte);
            acces.transferts().enregistrer(transfert, commande.versionLue(), Optional.of(charge));
            services.evenements().publier(new ChargeInterneInscrite(charge.locataire(), transfert.id().valeur(),
                    transfert.entete().numero().valeur(), new ChargeInterneInscrite.Sites(charge.imputation().site().valeur(),
                    charge.imputation().origine().valeur()), charge.montant(), modification.le()));
            return new VersionEnregistreeVue(transfert.revision().version().numero());
        });
    }

    private static TransfertIntersite.ReceptionSaisie saisie(RecevoirTransfertCommande.Reception reception) {
        ErreursValidation erreurs = new ErreursValidation();
        List<Quantite> recues = new ArrayList<>();
        List<Optional<BigDecimal>> saisies = reception.quantitesRecues();
        for (int rang = 0; rang < saisies.size(); rang++) {
            if (saisies.get(rang).isEmpty()) {
                erreurs.ajouter("lignes[" + rang + "].quantiteRecue", TransfertIntersite.QUANTITE_RECUE_INVALIDE);
            }
            recues.add(new Quantite(saisies.get(rang).orElse(BigDecimal.ZERO)));
        }
        Optional<Motif> motif = reception.motif().filter(texte -> !texte.isBlank()).flatMap(texte -> erreurs.champ(() -> new Motif(texte)));
        erreurs.verifier();
        return new TransfertIntersite.ReceptionSaisie(recues, motif);
    }
}
