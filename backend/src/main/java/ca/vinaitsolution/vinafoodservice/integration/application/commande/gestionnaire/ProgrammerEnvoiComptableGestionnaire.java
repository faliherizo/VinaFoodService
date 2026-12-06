package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiComptableCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;

import java.math.RoundingMode;

/**
 * Programme l'envoi d'un fait au système comptable (VF-27, ENF-04 ; ADR 0161), dans la transaction qui le crée et sans appel réseau :
 * rien si le connecteur financier est absent, inactif ou n'assure pas cet envoi ; un seul envoi par fait et par nature (rejouer le fait
 * ne programme rien de plus). Le premier essai a lieu au prochain passage.
 */
public class ProgrammerEnvoiComptableGestionnaire {

    private final ConnecteurComptableRepository connecteurs;
    private final EnvoiComptableRepository envois;
    private final GenerateurIdentifiant identifiants;
    private final Horloge horloge;

    public ProgrammerEnvoiComptableGestionnaire(ConnecteurComptableRepository connecteurs, EnvoiComptableRepository envois,
                                                GenerateurIdentifiant identifiants, Horloge horloge) {
        this.connecteurs = connecteurs;
        this.envois = envois;
        this.identifiants = identifiants;
        this.horloge = horloge;
    }

    /** @return vrai si un envoi a été programmé */
    public boolean traiter(ProgrammerEnvoiComptableCommande commande) {
        TypeEnvoiComptable type = TypeEnvoiComptable.valueOf(commande.ecriture().nature().name());
        boolean assure = connecteurs.charger(commande.locataire()).filter(connecteur -> connecteur.assure(type.capacite())).isPresent();
        return assure && envois.programmer(EnvoiComptable.programmer(new EnvoiComptableId(identifiants.nouveau()), commande.locataire(),
                objet(type, commande.ecriture()), horloge.maintenant()));
    }

    private static EnvoiComptable.Objet objet(TypeEnvoiComptable type, EcritureComptableVue ecriture) {
        return new EnvoiComptable.Objet(type, ecriture.piece().fait(), ecriture.piece().reference(), new EnvoiComptable.Contenu(
                ecriture.imputation().site(), ecriture.imputation().fournisseur(), ecriture.piece().date(),
                ecriture.somme().montant().setScale(2, RoundingMode.HALF_UP), ecriture.somme().devise()));
    }
}
