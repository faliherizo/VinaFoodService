package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneCommandee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroLotAnnonce;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Fabrique d'objets FICTIFS des échanges fournisseurs (VF-28) pour les tests. */
public final class EchangesFabrique {

    public static final Instant LE = Instant.parse("2026-12-01T14:00:00Z");
    public static final Acteur AUTEUR = new Acteur("admin-essai");
    public static final String HOTE = "api.fournisseur-fictif.example";
    public static final String ADRESSE = "https://" + HOTE + "/v1";
    public static final String NUMERO_COMMANDE = "C-2026-0042";

    private EchangesFabrique() {
    }

    public static LocataireId locataire() {
        return new LocataireId(UUID.randomUUID());
    }

    public static FournisseurId fournisseur() {
        return new FournisseurId(UUID.randomUUID());
    }

    public static Modification modification(long versionLue) {
        return new Modification(new VersionAgregat(versionLue), AUTEUR, LE);
    }

    public static HotesAutorises hotes() {
        return new HotesAutorises(Set.of(HOTE));
    }

    public static Connecteur.Parametres parametres(String protocole, Set<Capacite> capacites) {
        return new Connecteur.Parametres(new CodeProtocole(protocole), Optional.of(new AdresseConnecteur(ADRESSE)),
                Optional.of(new ReferenceSecret("fournisseur-essai")), capacites, FrequenceTirage.A_LA_DEMANDE, true);
    }

    public static Connecteur connecteur(LocataireId locataire, FournisseurId fournisseur, String protocole, Set<Capacite> capacites) {
        return Connecteur.regler(locataire, fournisseur, new Connecteur.Reglage(parametres(protocole, capacites), hotes()), modification(0));
    }

    public static Connecteur connecteur(String protocole, Capacite... capacites) {
        return connecteur(locataire(), fournisseur(), protocole, Set.of(capacites));
    }

    public static EnvoiBon envoi(LocataireId locataire, FournisseurId fournisseur, UUID commande) {
        return EnvoiBon.programmer(new EnvoiBonId(UUID.randomUUID()), locataire, new EnvoiBon.Destination(fournisseur, commande,
                NUMERO_COMMANDE, "{\"numeroCommande\":\"" + NUMERO_COMMANDE + "\"}"), LE);
    }

    /** Envoi programmé du bon de cet avenant de la commande (0 : bon d'origine ; VF-92). */
    public static EnvoiBon envoi(LocataireId locataire, FournisseurId fournisseur, UUID commande, int avenant) {
        return EnvoiBon.programmer(new EnvoiBonId(UUID.randomUUID()), locataire, new EnvoiBon.Destination(fournisseur, commande,
                NUMERO_COMMANDE, "{\"numeroCommande\":\"" + NUMERO_COMMANDE + "\"}", avenant), LE);
    }

    /** Envoi après ce nombre d'essais échoués (abandonné au maximum de la politique par défaut). */
    public static EnvoiBon echoue(EnvoiBon envoi, int essais) {
        EnvoiBon echoue = envoi;
        for (int essai = 0; essai < essais; essai++) {
            echoue = echoue.echouer("integration.echanges.reseau", LE, PolitiqueResilience.PAR_DEFAUT);
        }
        return echoue;
    }

    public static LigneAvis ligne(String code, String quantite) {
        return new LigneAvis(new CodeProduit(code), new BigDecimal(quantite), Optional.empty());
    }

    /** Ligne qui annonce son lot et sa date de péremption (VF-53). */
    public static LigneAvis tracee(String code, String quantite, String lot, LocalDate peremption) {
        return new LigneAvis(new CodeProduit(code), new BigDecimal(quantite), Optional.empty(), new LigneAvis.Tracabilite(
                Optional.of(new NumeroLotAnnonce(lot)), Optional.of(peremption)));
    }

    public static LigneAvis substitut(String code, String quantite, String remplace) {
        return new LigneAvis(new CodeProduit(code), new BigDecimal(quantite), Optional.of(new CodeProduit(remplace)));
    }

    public static LigneCommandee commandee(String code, String quantite) {
        return new LigneCommandee(new CodeProduit(code), "Denrée " + code, "Caisse", new BigDecimal(quantite));
    }

    public static ContenuAvis contenu(String numero, LigneAvis... lignes) {
        return new ContenuAvis(new NumeroAvis(numero), NUMERO_COMMANDE, Optional.of(LocalDate.of(2026, 12, 3)), List.of(lignes));
    }

    /** Avis rattaché à cette commande, reçu à cet instant. */
    public static AvisLivraison avisDeCommande(LocataireId locataire, UUID commande, ContenuAvis contenu, Instant recuLe) {
        return new AvisLivraison(new AvisLivraisonId(UUID.randomUUID()), locataire, new AvisLivraison.Rattachement(fournisseur(),
                commande, UUID.randomUUID()), contenu, recuLe);
    }

    public static AvisLivraison avis(LocataireId locataire, FournisseurId fournisseur, UUID site, ContenuAvis contenu) {
        return new AvisLivraison(new AvisLivraisonId(UUID.randomUUID()), locataire, new AvisLivraison.Rattachement(fournisseur,
                UUID.randomUUID(), site), contenu, LE);
    }
}
