package ca.vinaitsolution.vinafoodservice.integration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ChargementComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.BilanChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CadencesComptables;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CapaciteComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Declenchement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeChargement;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Fabrique d'objets FICTIFS du connecteur financier (VF-27) pour les tests. */
public final class ComptabiliteFabrique {

    public static final String HOTE = "api.comptable-fictif.example";
    public static final String ADRESSE = "https://" + HOTE + "/odata";
    public static final String JETON = "https://" + HOTE + "/oauth/token";
    public static final String SECRET = "comptable-essai";
    public static final Set<CapaciteComptable> TOUTES = EnumSet.allOf(CapaciteComptable.class);

    private ComptabiliteFabrique() {
    }

    public static HotesAutorises hotes() {
        return new HotesAutorises(Set.of(HOTE));
    }

    public static ConnecteurComptable.Acces acces() {
        return new ConnecteurComptable.Acces(Optional.of(new AdresseConnecteur(ADRESSE)), Optional.of(new AdresseConnecteur(JETON)),
                Optional.of(new ReferenceSecret(SECRET)));
    }

    public static CadencesComptables cadences(int budgets, int factures) {
        return new CadencesComptables(new FrequenceTirage(budgets), new FrequenceTirage(factures));
    }

    public static ConnecteurComptable.Parametres parametres(String protocole, Set<CapaciteComptable> capacites, boolean actif) {
        ConnecteurComptable.Acces acces = "demonstration".equals(protocole) ? ConnecteurComptable.Acces.SANS_RESEAU : acces();
        return new ConnecteurComptable.Parametres(new CodeProtocole(protocole), acces, capacites,
                cadences(capacites.contains(CapaciteComptable.BUDGETS) ? 24 : 0,
                        capacites.contains(CapaciteComptable.FACTURES) || capacites.contains(CapaciteComptable.PAIEMENTS) ? 168 : 0),
                actif);
    }

    public static ConnecteurComptable connecteur(LocataireId locataire, String protocole, Set<CapaciteComptable> capacites, boolean actif) {
        return ConnecteurComptable.regler(locataire, new ConnecteurComptable.Reglage(parametres(protocole, capacites, actif), hotes()),
                EchangesFabrique.modification(0));
    }

    public static ConnecteurComptable connecteur(LocataireId locataire, String protocole) {
        return connecteur(locataire, protocole, TOUTES, true);
    }

    public static EnvoiComptable.Contenu contenu(UUID site, UUID fournisseur) {
        return new EnvoiComptable.Contenu(site, fournisseur, LocalDate.parse("2026-12-01"), new BigDecimal("1250.40"), "CAD");
    }

    public static EnvoiComptable envoi(LocataireId locataire, TypeEnvoiComptable type, UUID fait) {
        return EnvoiComptable.programmer(new EnvoiComptableId(UUID.randomUUID()), locataire, new EnvoiComptable.Objet(type, fait,
                "C-2026-0042", contenu(UUID.randomUUID(), UUID.randomUUID())), EchangesFabrique.LE);
    }

    public static ChargementComptable chargement(LocataireId locataire, TypeChargement type, Instant fin, Optional<String> echec) {
        ChargementComptable.Deroulement deroulement = new ChargementComptable.Deroulement(type, Declenchement.MANUEL, fin.minusSeconds(5),
                fin);
        ChargementComptableId id = new ChargementComptableId(UUID.randomUUID());
        return echec.map(code -> ChargementComptable.echoue(id, locataire, deroulement, code))
                .orElseGet(() -> ChargementComptable.reussi(id, locataire, deroulement, BilanChargement.VIDE.importee()));
    }

    /** Épuise les essais de la politique par défaut, pour obtenir un envoi abandonné. */
    public static EnvoiComptable abandonne(EnvoiComptable envoi, Instant le) {
        EnvoiComptable courant = envoi;
        for (int essai = 0; essai < PolitiqueResilience.PAR_DEFAUT.essaisMaximum(); essai++) {
            courant = courant.echouer("integration.echanges.reseau", le, PolitiqueResilience.PAR_DEFAUT);
        }
        return courant;
    }
}
