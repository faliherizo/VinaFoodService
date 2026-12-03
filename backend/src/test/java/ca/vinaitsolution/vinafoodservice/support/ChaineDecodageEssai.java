package ca.vinaitsolution.vinafoodservice.support;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.horloge.adaptateur.HorlogeSystemeAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesSessionLocale;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.ChaineDecodage;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.securite.DecodeurSessionLocale;

import java.time.Clock;
import java.util.Set;

/** Fin de chaîne de décodage pour les essais des configurations : tenants actifs fixés, aucune session locale en vigueur. */
public final class ChaineDecodageEssai {

    /** Clé éphémère partagée par les essais (générer une clé RSA coûte). */
    public static final CleSessionLocale CLE = CleSessionLocale.depuis(new ProprietesSessionLocale(null, null, null, null));

    private ChaineDecodageEssai() {
    }

    public static ChaineDecodage avecActifs(Set<LocataireId> actifs) {
        return new ChaineDecodage(new RegistreLocatairesFixe(actifs), new DecodeurSessionLocale(CLE, (tenant, sujet, methode, generation) -> false,
                new HorlogeSystemeAdaptateur(Clock.systemUTC())));
    }
}
