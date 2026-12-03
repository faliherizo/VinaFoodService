import type { ConnexionGateway } from "../identite/application/port/ConnexionGateway";
import type { OrganisationConnexion, OrganisationListee, ProfilConnexion } from "../identite/domaine/modele/Connexion";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";

/** Jeton lisible par la session de l'onglet, valide une heure ; le sujet distingue les profils. */
export function jetonDeTest(revendications: object): string {
  const charge = btoa(JSON.stringify({ exp: Math.floor(Date.now() / 1000) + 3600, ...revendications })).replace(/\+/g, "-")
    .replace(/\//g, "_").replace(/=+$/, "");
  return `entete.${charge}.signature`;
}

/** Doublure de la connexion de démonstration : profils fixés par le test, refus comme l'API hors profil local. */
export class ConnexionMemoire implements ConnexionGateway {
  profilsProposes: ProfilConnexion[] = [];
  /** Simule une API sans émetteur de démonstration (profils et sessions refusés). */
  estSansDemonstration = false;
  organisationsConnues: OrganisationConnexion[] = [];
  /** Codes des organisations proposées dans la liste ; les autres ne se joignent que par leur lien direct. */
  visibles: string[] = [];
  estCompteRattache = true;
  /** Délai d'inactivité du tenant, en minutes (ST-25). */
  inactiviteMinutes = 30;
  readonly codesInvitation: string[] = [];

  profils(): Promise<readonly ProfilConnexion[]> {
    if (this.estSansDemonstration) return Promise.reject(new ErreurApi(401, "commun.securite.non-authentifie", []));
    return Promise.resolve(this.profilsProposes);
  }

  ouvrir(profil: string): Promise<string> {
    const choisi = this.profilsProposes.find((propose) => propose.code === profil);
    if (choisi === undefined) return Promise.reject(new ErreurApi(404, "identite.demonstration.profil-inconnu", []));
    return Promise.resolve(jetonDeTest(choisi.portee === "plateforme"
      ? { sub: profil, portee: "plateforme", permissions: ["plateforme.locataires.lire"] } : { sub: profil, locataire: "tenant-a" }));
  }

  organisations(): Promise<readonly OrganisationListee[]> {
    return Promise.resolve(this.organisationsConnues.filter((organisation) => this.visibles.includes(organisation.code))
      .map(({ code, nom }) => ({ code, nom })));
  }

  /** Le code « panne » simule une API indisponible. */
  organisation(code: string): Promise<OrganisationConnexion | null> {
    if (code === "panne") return Promise.reject(new ErreurApi(500, "commun.erreur-interne", []));
    return Promise.resolve(this.organisationsConnues.find((organisation) => organisation.code === code) ?? null);
  }

  delaiInactivite(): Promise<number> {
    return Promise.resolve(this.inactiviteMinutes);
  }

  estRattachee(): Promise<boolean> {
    return Promise.resolve(this.estCompteRattache);
  }

  /** Seul le code « valide » rattache le compte, comme une invitation émise. */
  accepterInvitation(code: string): Promise<void> {
    this.codesInvitation.push(code);
    if (code !== "valide") return Promise.reject(new ErreurApi(422, "identite.invitation.invalide", []));
    this.estCompteRattache = true;
    return Promise.resolve();
  }
}
