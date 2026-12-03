import type { ConnexionLocaleGateway } from "../identite/application/port/ConnexionLocaleGateway";
import type { DefinitionMotDePasse, DemandeReinitialisation, IdentifiantsLocaux, PolitiqueMotDePasse } from "../identite/domaine/modele/ConnexionLocale";
import { ErreurApi, type ErreurDeChamp } from "../commun/domaine/erreur/ErreursApi";
import { jetonDeTest } from "./ConnexionMemoire";
import type { IssueAuthentification } from "../identite/domaine/modele/SecondFacteur";
import { issueApresMotDePasse, ORGANISATION_HORS_RESEAU, ORGANISATION_SANS_ENROLEMENT } from "./SecondFacteurMemoire";

/** Jeton de lien accepté par la doublure ; tout autre est expiré, déjà utilisé ou inconnu. */
export const JETON_LIEN_VALIDE = "lien-valide";
/** Jeton tronqué : refusé sur le champ `jeton` (400), avant toute recherche du lien. */
export const JETON_MAL_FORME = "lien-tronque";

/** Champs vides ou mal formés, refusés chacun sur son champ comme le font les objets valeur du serveur. */
function champsInvalides(saisie: Partial<IdentifiantsLocaux>): ErreurDeChamp[] {
  return [
    /^[a-z0-9-]+$/u.test(saisie.organisation ?? "") ? null : { champ: "organisation", code: "identite.connexion.organisation-invalide" },
    saisie.identifiant === "" ? { champ: "identifiant", code: "identite.utilisateur.sujet-invalide" } : null,
    saisie.motDePasse === "" ? { champ: "motDePasse", code: "identite.mot-de-passe.requis" } : null,
  ].filter((erreur) => erreur !== null);
}

/**
 * Doublure de la connexion locale : un compte connu par organisation et identifiant, même refus pour tout le reste (anti-énumération),
 * politique réduite à la longueur, la majuscule et le chiffre, chaque règle non respectée nommée comme le fait l'API ; un champ vide
 * ou mal formé est refusé (400) sur son champ, comme le font les objets valeur du serveur.
 */
export class ConnexionLocaleMemoire implements ConnexionLocaleGateway {
  comptes = new Map<string, string>([["cisss/mtremblay", "Secret-123"], [`${ORGANISATION_HORS_RESEAU}/mtremblay`, "Secret-123"],
    [`${ORGANISATION_SANS_ENROLEMENT}/mtremblay`, "Secret-123"]]);
  longueurMinimale = 10;
  readonly demandes: DemandeReinitialisation[] = [];
  readonly definitions: DefinitionMotDePasse[] = [];
  /** Fermetures des sessions locales demandées au serveur (déconnexion). */
  fermetures = 0;
  estFermetureRefusee = false;
  /** Jeton rendu au renouvellement ; `null` : refusé (session révoquée entre-temps). */
  jetonRenouvele: string | null = null;
  renouvellements = 0;

  /** L'organisation « debit » simule le plafond de débit (429) ; « saturee », la capacité dépassée (503) ; hors réseau, le second facteur (VM-06). */
  ouvrirSession({ organisation, identifiant, motDePasse }: IdentifiantsLocaux): Promise<IssueAuthentification> {
    const erreurs = champsInvalides({ organisation, identifiant, motDePasse });
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", erreurs));
    if (organisation === "debit") return Promise.reject(new ErreurApi(429, "identite.connexion.debit-depasse", []));
    if (organisation === "saturee") return Promise.reject(new ErreurApi(503, "identite.connexion.capacite-depassee", []));
    if (this.comptes.get(`${organisation}/${identifiant}`) !== motDePasse) {
      return Promise.reject(new ErreurApi(401, "identite.connexion.refusee", []));
    }
    return issueApresMotDePasse(organisation, jetonDeTest({ generation: 1, sub: identifiant, locataire: "tenant-a" }));
  }

  /** L'organisation « panne » simule une API indisponible. */
  demanderReinitialisation(demande: DemandeReinitialisation): Promise<void> {
    const erreurs = champsInvalides(demande);
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", erreurs));
    if (demande.organisation === "panne") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    this.demandes.push(demande);
    return Promise.resolve();
  }

  /** Les jetons « panne-reseau » et « panne-api » simulent un réseau coupé et une API en erreur. */
  definirMotDePasse(definition: DefinitionMotDePasse): Promise<void> {
    this.definitions.push(definition);
    if (definition.jeton === "panne-reseau") return Promise.reject(new TypeError("Failed to fetch"));
    if (definition.jeton === "panne-api") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    if (definition.jeton === JETON_MAL_FORME) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "jeton", code: "identite.reinitialisation.jeton-invalide" }]));
    }
    if (definition.jeton !== JETON_LIEN_VALIDE) return Promise.reject(new ErreurApi(422, "identite.reinitialisation.lien-invalide", []));
    const erreurs = [
      definition.motDePasse.length < this.longueurMinimale ? "longueur-minimale" : null,
      /\p{Lu}/u.test(definition.motDePasse) ? null : "majuscule",
      /\d/u.test(definition.motDePasse) ? null : "chiffre",
    ].filter((regle) => regle !== null).map((regle) => ({ champ: "motDePasse", code: `identite.mot-de-passe.${regle}` }));
    if (erreurs.length > 0) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", erreurs));
    return Promise.resolve();
  }

  /** L'organisation « panne » simule une API indisponible. */
  politique(organisation: string): Promise<PolitiqueMotDePasse> {
    if (organisation === "panne") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    return Promise.resolve({ longueurMinimale: this.longueurMinimale });
  }

  fermerSessions(): Promise<void> {
    this.fermetures += 1;
    return this.estFermetureRefusee ? Promise.reject(new ErreurApi(401, "commun.securite.non-authentifie", [])) : Promise.resolve();
  }

  renouvelerSession(): Promise<string> {
    this.renouvellements += 1;
    return this.jetonRenouvele === null ? Promise.reject(new ErreurApi(401, "commun.securite.non-authentifie", []))
      : Promise.resolve(this.jetonRenouvele);
  }
}
