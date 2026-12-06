package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.integration.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixAppliqueeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixRecueVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PrixTireVue;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.ChargerListePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire.ChargerListePrixGestionnaire;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ListePrixChargeeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Cible des listes de prix reçues par API (VF-28, EF-09 ; ADR 0157), publiée au module integration : la liste est remise à la commande de
 * la tarification au format du fichier de VF-03 ({@code code_produit;prix}, valeurs citées : rien ne s'y lit comme un séparateur ni une
 * formule), source {@code API}. Le même contrôle s'applique : fournisseur du tenant, date bornée, lignes contrôlées aux frontières, prix en
 * ajout seul, quarantaine au-delà du seuil du tenant. Le gestionnaire reçu agit pour tout le tenant : le compte de service du connecteur
 * n'a pas de portée d'utilisateur, et l'administrateur qui tire à la demande a déjà été autorisé par integration.
 */
public class ListesPrixConnecteurAdaptateur implements CibleListesPrix {

    private final ChargerListePrixGestionnaire chargement;

    public ListesPrixConnecteurAdaptateur(ChargerListePrixGestionnaire chargement) {
        this.chargement = chargement;
    }

    @Override
    public ListePrixAppliqueeVue charger(LocataireId locataire, ListePrixRecueVue liste) {
        ListePrixChargeeVue chargee = chargement.traiter(new ChargerListePrixCommande(locataire, new ChargerListePrixCommande.Saisie(
                Optional.of(liste.fournisseur()), Optional.of(liste.liste().enVigueurLe()), fichier(liste.liste().prix())), liste.auteur(),
                SourcePrix.API));
        return new ListePrixAppliqueeVue(chargee.id(), chargee.etat(), chargee.nombreLignes(), chargee.enQuarantaine(), chargee.enErreur());
    }

    static byte[] fichier(List<PrixTireVue> prix) {
        return prix.stream().map(ligne -> citer(ligne.codeProduit()) + ";" + citer(ligne.prix()))
                .collect(Collectors.joining("\n", "code_produit;prix\n", "\n")).getBytes(StandardCharsets.UTF_8);
    }

    private static String citer(String valeur) {
        return "\"" + valeur.replace("\"", "\"\"") + "\"";
    }
}
