import type { FournisseurIdentite } from "../../application/port/FournisseurIdentite";
import type { CibleConnexion } from "../../domaine/modele/Connexion";

/** Stockage de l'onglet (`sessionStorage`). */
export interface StockageOidc {
  getItem(cle: string): string | null;
  setItem(cle: string, valeur: string): void;
  removeItem(cle: string): void;
}

/** Primitives du navigateur, injectées pour les tests : aléa et empreinte SHA-256. */
export interface CryptoOidc {
  aleatoire(octets: number): Uint8Array;
  sha256(texte: string): Promise<Uint8Array>;
}

/** Requête HTTP vers le fournisseur (`fetch` du navigateur). */
export type TransportOidc = (adresse: string, options?: RequestInit) => Promise<Response>;

interface ConfigurationPublique {
  readonly authorization_endpoint: string;
  readonly token_endpoint: string;
}

interface ReponseJeton {
  readonly access_token: string;
  readonly id_token?: string;
  readonly refresh_token?: string;
  readonly refresh_expires_in?: number;
}

export const CLE_DEMANDE = "vinafood.oidc.demande";
export const CLE_RENOUVELLEMENT = "vinafood.oidc.renouvellement";
export const CLE_INACTIVITE = "vinafood.oidc.inactivite";
export const CLE_CIBLE = "vinafood.oidc.cible";
const INACTIVITE_DEFAUT = 30 * 60_000;

/** Base64 URL sans remplissage (RFC 7636). */
export function base64Url(octets: Uint8Array): string {
  return btoa(String.fromCharCode(...octets)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

/** Nonce de l'`id_token` (OIDC Core §3.1.3.7) : absent de la réponse, rien à vérifier ; présent, il doit être celui de la demande. */
export function nonceDuJeton(jeton: string | undefined): string | undefined {
  const charge = jeton?.split(".")[1];
  if (charge === undefined) return undefined;
  const json = atob(charge.replace(/-/g, "+").replace(/_/g, "/")) ;
  return (JSON.parse(json) as { readonly nonce?: string }).nonce;
}

/**
 * Flux « authorization code » avec PKCE (S256) et nonce. Par défaut, le royaume servi sous la même origine (`/oidc`, ADR 0026) ; pour
 * une organisation, le fournisseur que l'éditeur a inscrit pour elle (MT-12 a, ADR 0036), dont l'étendue d'API est demandée : sans
 * elle, Entra ID émettrait un jeton destiné à Microsoft Graph, que l'API ne peut pas vérifier.
 */
export class FournisseurIdentiteHttp implements FournisseurIdentite {
  constructor(
    private readonly origine: string,
    private readonly royaume: string,
    private readonly client: string,
    private readonly dependances: { readonly stockage: StockageOidc; readonly crypto: CryptoOidc; readonly transport: TransportOidc },
  ) {}

  async estDisponible(): Promise<boolean> {
    try {
      await this.configuration(this.parDefaut());
      return true;
    } catch {
      return false;
    }
  }

  async adresseConnexion(retour: string, organisation?: CibleConnexion): Promise<string> {
    const cible = organisation ?? this.parDefaut();
    const configuration = await this.configuration(cible);
    const verificateur = base64Url(this.dependances.crypto.aleatoire(48));
    const etat = base64Url(this.dependances.crypto.aleatoire(24));
    const nonce = base64Url(this.dependances.crypto.aleatoire(24));
    this.dependances.stockage.setItem(CLE_DEMANDE, JSON.stringify({ verificateur, etat, nonce, retour }));
    this.dependances.stockage.setItem(CLE_CIBLE, JSON.stringify(cible));
    const parametres = new URLSearchParams({ client_id: cible.client, response_type: "code", scope: `openid ${cible.etendue}`.trim(),
      redirect_uri: this.redirection(), state: etat, nonce, code_challenge_method: "S256",
      code_challenge: base64Url(await this.dependances.crypto.sha256(verificateur)) });
    return `${configuration.authorization_endpoint}?${parametres.toString()}`;
  }

  async echanger(code: string, etat: string): Promise<{ readonly jeton: string; readonly retour: string }> {
    const demande = JSON.parse(this.dependances.stockage.getItem(CLE_DEMANDE) ?? "{}") as Partial<Record<"verificateur" | "etat" | "nonce" | "retour", string>>;
    this.dependances.stockage.removeItem(CLE_DEMANDE);
    if (demande.etat === undefined || demande.etat !== etat || demande.verificateur === undefined) throw new Error("État de connexion invalide");
    const jeton = await this.jetons({ grant_type: "authorization_code", code, redirect_uri: this.redirection(),
      code_verifier: demande.verificateur }, demande.nonce);
    return { jeton, retour: demande.retour ?? "/" };
  }

  async renouveler(): Promise<string | null> {
    const renouvellement = this.dependances.stockage.getItem(CLE_RENOUVELLEMENT);
    if (renouvellement === null) return null;
    try {
      return await this.jetons({ grant_type: "refresh_token", refresh_token: renouvellement });
    } catch {
      this.oublier();
      return null;
    }
  }

  inactivite(): number | null {
    const valeur = Number(this.dependances.stockage.getItem(CLE_INACTIVITE));
    return valeur > 0 ? valeur : null;
  }

  oublier(): void {
    this.dependances.stockage.removeItem(CLE_RENOUVELLEMENT);
    this.dependances.stockage.removeItem(CLE_INACTIVITE);
    this.dependances.stockage.removeItem(CLE_CIBLE);
  }

  private async jetons(corps: Readonly<Record<string, string>>, nonce?: string): Promise<string> {
    const cible = this.cibleMemorisee();
    const configuration = await this.configuration(cible);
    const reponse = await this.dependances.transport(configuration.token_endpoint, { method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" }, body: new URLSearchParams({ client_id: cible.client, ...corps }) });
    if (!reponse.ok) throw new Error(`Jeton refusé (${String(reponse.status)})`);
    const jetons = await reponse.json() as ReponseJeton;
    const recu = nonceDuJeton(jetons.id_token);
    if (nonce !== undefined && recu !== undefined && recu !== nonce) throw new Error("Nonce de connexion invalide");
    if (jetons.refresh_token !== undefined) this.dependances.stockage.setItem(CLE_RENOUVELLEMENT, jetons.refresh_token);
    this.dependances.stockage.setItem(CLE_INACTIVITE, String((jetons.refresh_expires_in ?? INACTIVITE_DEFAUT / 1000) * 1000));
    return jetons.access_token;
  }

  private parDefaut(): CibleConnexion {
    return { emetteur: `${this.origine}/oidc/realms/${encodeURIComponent(this.royaume)}`, client: this.client, etendue: "" };
  }

  /** Fournisseur de la connexion en cours, mémorisé dans l'onglet : le retour et le renouvellement s'adressent au même. */
  private cibleMemorisee(): CibleConnexion {
    const memorisee = this.dependances.stockage.getItem(CLE_CIBLE);
    return memorisee === null ? this.parDefaut() : JSON.parse(memorisee) as CibleConnexion;
  }

  private async configuration(cible: CibleConnexion): Promise<ConfigurationPublique> {
    const reponse = await this.dependances.transport(`${cible.emetteur.replace(/\/$/, "")}/.well-known/openid-configuration`);
    if (!reponse.ok) throw new Error("Fournisseur d'identité indisponible");
    return await reponse.json() as ConfigurationPublique;
  }

  private redirection(): string {
    return `${this.origine}/connexion/organisation`;
  }
}
