import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { SecondFacteurGateway } from "../identite/application/port/SecondFacteurGateway";
import type {
  ConfirmationEnrolement, EnrolementSecondFacteur, EtatSecondFacteur, IssueAuthentification, VerificationSecondFacteur,
} from "../identite/domaine/modele/SecondFacteur";
import { jetonDeTest } from "./ConnexionMemoire";

/** Défi que la doublure émet ; `estDefiExpire` simule son expiration ou ses essais épuisés (401 `defi-invalide`). */
export const DEFI_VALIDE = "defi-valide";
/** Code TOTP juste de la doublure ; un code bien formé mais différent est refusé (401 / 422 `code-invalide`). */
export const CODE_JUSTE = "123456";
/** Organisation hors des plages internes : le mot de passe juste rend un défi (202, CA-7). */
export const ORGANISATION_HORS_RESEAU = "externe";
/** Mot de passe juste du compte, ressaisi à l'enrôlement (ASVS V3.7.1) ; tout autre est refusé (403). */
export const MOT_DE_PASSE_JUSTE = "Secret-2026";
/** Organisation hors réseau dont le compte n'a pas de second facteur enrôlé (403, CA-11). */
export const ORGANISATION_SANS_ENROLEMENT = "non-enrole";

/** Enrôlement rendu par la doublure : clé groupée par 4, matrice carrée de 21 modules. */
export const ENROLEMENT: EnrolementSecondFacteur = {
  cle: "JBSW Y3DP EHPK 3PXP",
  uri: "otpauth://totp/VinaFoodService:mtremblay?secret=JBSWY3DPEHPK3PXP&issuer=VinaFoodService",
  qr: Array.from({ length: 21 }, (_, rangee) => Array.from({ length: 21 }, (_, colonne) => ((rangee + colonne) % 2 === 0 ? "1" : "0")).join("")),
};

/** Après un mot de passe juste : session directe sur le réseau interne, défi hors réseau, refus sans second facteur enrôlé. */
export function issueApresMotDePasse(organisation: string, jeton: string): Promise<IssueAuthentification> {
  if (organisation === ORGANISATION_SANS_ENROLEMENT) {
    return Promise.reject(new ErreurApi(403, "identite.second-facteur.enrolement-requis", []));
  }
  if (organisation === ORGANISATION_HORS_RESEAU) {
    return Promise.resolve({ nature: "defi", defi: { defi: DEFI_VALIDE, expireLe: "2026-11-27T20:05:00Z" } });
  }
  return Promise.resolve({ nature: "session", jeton });
}

/** Refus d'un code mal formé, porté par le champ `code` comme le fait l'objet valeur du serveur (400). */
function refusDeForme(): ErreurApi {
  return new ErreurApi(400, "commun.validation.invalide", [{ champ: "code", code: "identite.second-facteur.code-format" }]);
}

/** Doublure du second facteur : un défi, un code juste, un enrôlement à confirmer, comme le contrat de VM-06 §4. */
export class SecondFacteurMemoire implements SecondFacteurGateway {
  estActif = false;
  codesSecoursRestants = 10;
  estEtatRefuse = false;
  /** Le défi a expiré ou épuisé ses essais entre son émission et la vérification. */
  estDefiExpire = false;
  readonly verifications: VerificationSecondFacteur[] = [];
  /** Enrôlement en attente de confirmation ; remis à faux, il simule une attente expirée ou remplacée (404). */
  estEnrolementEnCours = false;
  /** Demande venue d'hors du réseau de l'établissement : l'enrôlement est refusé (403 `enrolement-requis`). */
  estHorsReseau = false;
  /** Mots de passe ressaisis reçus, dans l'ordre. */
  readonly motsDePasse: string[] = [];

  verifier(verification: VerificationSecondFacteur): Promise<string> {
    this.verifications.push(verification);
    if (this.estDefiExpire) {
      return Promise.reject(new ErreurApi(401, "identite.second-facteur.defi-invalide", []));
    }
    if (!/^[0-9a-z-]{6,}$/u.test(verification.code)) return Promise.reject(refusDeForme());
    if (verification.code !== CODE_JUSTE) return Promise.reject(new ErreurApi(401, "identite.second-facteur.code-invalide", []));
    return Promise.resolve(jetonDeTest({ generation: 1, sub: "mtremblay", locataire: "tenant-a", amr: ["pwd", "otp"] }));
  }

  etat(): Promise<EtatSecondFacteur> {
    if (this.estEtatRefuse) return Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse", []));
    return Promise.resolve({ estActif: this.estActif, codesSecoursRestants: this.codesSecoursRestants });
  }

  demarrerEnrolement(motDePasse: string): Promise<EnrolementSecondFacteur> {
    this.motsDePasse.push(motDePasse);
    const refus = this.refusDeReauthentification(motDePasse);
    if (refus !== undefined) return Promise.reject(refus);
    if (this.estActif) return Promise.reject(new ErreurApi(409, "identite.second-facteur.deja-actif", []));
    this.estEnrolementEnCours = true;
    return Promise.resolve(ENROLEMENT);
  }

  confirmerEnrolement({ code, motDePasse }: ConfirmationEnrolement): Promise<readonly string[]> {
    this.motsDePasse.push(motDePasse);
    const refus = this.refusDeReauthentification(motDePasse);
    if (refus !== undefined) return Promise.reject(refus);
    if (!this.estEnrolementEnCours) return Promise.reject(new ErreurApi(404, "identite.second-facteur.enrolement-introuvable", []));
    if (!/^\d{6}$/u.test(code)) return Promise.reject(refusDeForme());
    if (code !== CODE_JUSTE) return Promise.reject(new ErreurApi(422, "identite.second-facteur.code-invalide", []));
    this.estActif = true;
    return Promise.resolve(Array.from({ length: 10 }, (_, rang) => `secours-${String(rang + 1).padStart(2, "0")}`));
  }

  /** Hors réseau : 403 `enrolement-requis` ; mot de passe absent : 400 sur le champ ; faux : 403 `reauthentification-refusee`. */
  private refusDeReauthentification(motDePasse: string): ErreurApi | undefined {
    if (this.estHorsReseau) return new ErreurApi(403, "identite.second-facteur.enrolement-requis", []);
    if (motDePasse === "") {
      return new ErreurApi(400, "commun.validation.invalide", [{ champ: "motDePasse", code: "identite.mot-de-passe.requis" }]);
    }
    if (motDePasse !== MOT_DE_PASSE_JUSTE) return new ErreurApi(403, "identite.second-facteur.reauthentification-refusee", []);
    return undefined;
  }
}
