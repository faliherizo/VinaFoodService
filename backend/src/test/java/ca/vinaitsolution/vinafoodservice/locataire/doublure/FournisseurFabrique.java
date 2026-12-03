package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.FournisseurIdentite;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.AdressesFournisseur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.ClientOidc;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.RevendicationSujet;

public final class FournisseurFabrique {

    private FournisseurFabrique() {
    }

    public static FournisseurIdentite actif(LocataireId locataire, String emetteur) {
        return fournisseur(locataire, emetteur, true);
    }

    /** Fournisseur actif, l'organisation proposée dans la liste de la page Connexion (MT-12 b). */
    public static FournisseurIdentite visible(LocataireId locataire, String emetteur) {
        FournisseurIdentite actif = actif(locataire, emetteur);
        return new FournisseurIdentite(locataire, actif.adresses(), actif.client(),
                new FournisseurIdentite.Reglage(actif.reglage().revendication(), true, true));
    }

    public static FournisseurIdentite fournisseur(LocataireId locataire, String emetteur, boolean estActif) {
        return new FournisseurIdentite(locataire, new AdressesFournisseur(emetteur, emetteur + "/cles"),
                new ClientOidc("client", "api", "api://x/acces"), new FournisseurIdentite.Reglage(new RevendicationSujet("oid"), estActif, false));
    }
}
