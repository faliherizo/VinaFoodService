import type { FournisseurIdentite } from "../identite/application/port/FournisseurIdentite";
import type { CibleConnexion } from "../identite/domaine/modele/Connexion";

/** Doublure du fournisseur d'identité (ST-14) : disponibilité, échange et renouvellement programmables. */
export class FournisseurIdentiteMemoire implements FournisseurIdentite {
  disponible = false;
  jetonEchange = "";
  retour = "/";
  echangeRefuse = false;
  jetonRenouvele: string | null = null;
  delaiInactivite: number | null = null;
  readonly demandes: string[] = [];
  readonly cibles: (CibleConnexion | undefined)[] = [];
  oublis = 0;
  /** Le fournisseur ne répond pas : sa configuration publique est illisible. */
  estAdresseRefusee = false;

  estDisponible(): Promise<boolean> {
    return Promise.resolve(this.disponible);
  }

  adresseConnexion(retour: string, organisation?: CibleConnexion): Promise<string> {
    this.demandes.push(retour);
    this.cibles.push(organisation);
    if (this.estAdresseRefusee) return Promise.reject(new Error("fournisseur injoignable"));
    return Promise.resolve(`/oidc/connexion?retour=${encodeURIComponent(retour)}`);
  }

  echanger(code: string, etat: string): Promise<{ readonly jeton: string; readonly retour: string }> {
    if (this.echangeRefuse || code === "" || etat === "") return Promise.reject(new Error("refus"));
    return Promise.resolve({ jeton: this.jetonEchange, retour: this.retour });
  }

  renouveler(): Promise<string | null> {
    return Promise.resolve(this.jetonRenouvele);
  }

  inactivite(): number | null {
    return this.delaiInactivite;
  }

  oublier(): void {
    this.oublis += 1;
    this.delaiInactivite = null;
  }
}
