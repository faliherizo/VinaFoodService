package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.EnvoiVerifie;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ValorisationTransferts;
import ca.vinaitsolution.vinafoodservice.finance.application.service.VerificationEnvoi;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TransfertCreeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TransfertIntersite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.NumerosTransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresFinanceRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.TransfertRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Envoie un transfert intersites (VF-23, EF-54 ; ADR 0134) : vérifié champ par champ, valorisé à l'estimation ; au-delà du seuil du
 * tenant, il attend l'approbation ; sinon il est expédié dans la même unité de travail — sortie de l'inventaire de l'émetteur sous
 * son verrou, valeur figée, transfert enregistré — ou rien n'est écrit.
 */
public class EnvoyerTransfertGestionnaire {

    private final Depots depots;
    private final Services services;

    /** Transferts, compteur des numéros et paramètres du tenant. */
    public record Depots(TransfertRepository transferts, NumerosTransfertRepository numeros, ParametresFinanceRepository parametres) {
    }

    /** Vérification, valorisation, unité de travail, horloge et identifiants. */
    public record Services(VerificationEnvoi verification, ValorisationTransferts valorisation, UniteDeTravailFinance unite,
                           Horloge horloge, GenerateurIdentifiant identifiants) {
    }

    public EnvoyerTransfertGestionnaire(Depots depots, Services services) {
        this.depots = depots;
        this.services = services;
    }

    public TransfertCreeVue traiter(EnvoyerTransfertCommande commande) {
        LocataireId locataire = commande.locataire();
        EnvoiVerifie envoi = services.verification().verifier(commande);
        List<LigneTransfert> lignes = lignes(envoi, services.valorisation().estimer(locataire, envoi));
        SeuilApprobation seuil = depots.parametres().charger(locataire).map(ParametresFinance::seuil).orElse(SeuilApprobation.AUCUN);
        Acte acte = new Acte(commande.auteur(), services.horloge().maintenant());
        TransfertId id = new TransfertId(services.identifiants().nouveau());
        return services.unite().executer(() -> {
            int annee = services.horloge().aujourdhui().getYear();
            TransfertIntersite.Entete entete = new TransfertIntersite.Entete(NumeroTransfert.de(annee,
                    depots.numeros().prochain(locataire, annee)), envoi.nature(), envoi.itineraire(), envoi.typeCharge());
            TransfertIntersite transfert = TransfertIntersite.envoyer(id, locataire, entete, new TransfertIntersite.Envoi(acte, lignes, seuil));
            if (transfert.estAExpedier()) {
                transfert.expedier(services.valorisation().expedier(transfert, acte), acte.le());
            }
            depots.transferts().ajouter(transfert);
            return new TransfertCreeVue(id.valeur(), entete.numero().valeur(), transfert.etat().name());
        });
    }

    private static List<LigneTransfert> lignes(EnvoiVerifie envoi, List<Valorisation> estimees) {
        List<LigneTransfert> lignes = new ArrayList<>();
        for (int rang = 0; rang < envoi.lignes().size(); rang++) {
            EnvoiVerifie.LigneVerifiee ligne = envoi.lignes().get(rang);
            lignes.add(new LigneTransfert(rang + 1, ligne.objet(), ligne.quantite(), estimees.get(rang), Optional.empty(), ligne.lots()));
        }
        return lignes;
    }
}
