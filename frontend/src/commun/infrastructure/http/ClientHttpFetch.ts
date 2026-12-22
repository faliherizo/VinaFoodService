import type { ClientHttp, EvenementFlux } from "../../application/port/ClientHttp";
import type { Session } from "../../application/port/Session";
import type { FichierTelecharge } from "../../domaine/modele/FichierTelecharge";
import { ErreurApi, RefusDebit, type ConflitVersion, type ErreurDeChamp } from "../../domaine/erreur/ErreursApi";

interface ProblemeDto {
  readonly code?: string;
  readonly erreurs?: readonly ErreurDeChamp[];
  readonly auteur?: string;
  readonly modifieLe?: string;
}

/** Un 409 d'édition concurrente nomme l'auteur et l'instant de la version courante ; tout autre problème n'a pas de conflit. */
function conflitDe(probleme: ProblemeDto): ConflitVersion | null {
  return probleme.auteur === undefined || probleme.modifieLe === undefined ? null
    : { auteur: probleme.auteur, modifieLe: probleme.modifieLe };
}

const CODE_INCONNU = "commun.erreur-interne";
const NOM_PAR_DEFAUT = "export";

/** Nom de fichier de l'en-tête `Content-Disposition` (RFC 6266) : forme encodée `filename*` d'abord, puis `filename`. */
export function nomDuFichier(disposition: string | null): string {
  const encode = /filename\*=UTF-8''([^;]+)/i.exec(disposition ?? "");
  if (encode?.[1] !== undefined) return decodeURIComponent(encode[1]);
  const simple = /filename="?([^";]+)"?/i.exec(disposition ?? "");
  return simple?.[1] ?? NOM_PAR_DEFAUT;
}

const NON_AUTHENTIFIE = 401;
const TROP_DE_REQUETES = 429;
const EVENEMENT_PAR_DEFAUT = "message";
const FIN_DE_TRAME = /\r?\n\r?\n/u;
const FIN_DE_LIGNE = /\r?\n/u;

/** Trames complètes d'un tampon `text/event-stream` (séparées par une ligne vide) et le reste, encore incomplet. */
export function decouperTrames(tampon: string): { readonly trames: readonly string[]; readonly reste: string } {
  const morceaux = tampon.split(FIN_DE_TRAME);
  return { trames: morceaux.slice(0, -1), reste: morceaux.at(-1) ?? "" };
}

/**
 * Événement d'une trame : champs `event` et `data` (plusieurs lignes `data` jointes par un saut de ligne) ; commentaire (`:`) et
 * champ inconnu ignorés ; une trame sans donnée (battement) ne produit rien.
 */
export function lireTrame(trame: string): EvenementFlux | null {
  let nom = EVENEMENT_PAR_DEFAUT;
  const donnees: string[] = [];
  for (const ligne of trame.split(FIN_DE_LIGNE)) {
    const separateur = ligne.indexOf(":");
    const champ = separateur < 0 ? ligne : ligne.slice(0, separateur);
    const valeur = separateur < 0 ? "" : ligne.slice(separateur + 1).replace(/^ /u, "");
    if (champ === "event") nom = valeur;
    if (champ === "data") donnees.push(valeur);
  }
  return donnees.length === 0 ? null : { nom, donnees: donnees.join("\n") };
}

/** Délai d'un en-tête `Retry-After` exprimé en secondes, en millisecondes ; `null` sans en-tête ou s'il n'est pas un entier. */
export function reessayerDans(entete: string | null): number | null {
  return entete !== null && /^\d+$/u.test(entete.trim()) ? Number(entete.trim()) * 1_000 : null;
}

/** En-tête `If-Match` de la version lue (étiquette forte, ADR 0040), s'il y en a une. */
function siCorrespond(version: number | undefined): RequestInit {
  return version === undefined ? {} : { headers: { "If-Match": `"${String(version)}"` } };
}

/**
 * `fetch` vers l'API : jeton porteur d'une session ouverte seulement (un jeton expiré n'est pas envoyé), langue négociée, problèmes
 * RFC 9457 convertis en {@link ErreurApi}. Un refus d'authentification ferme la session : la garde renvoie à la connexion (MT-02 ter).
 */
export class ClientHttpFetch implements ClientHttp {
  constructor(
    private readonly session: Session,
    private readonly langue: () => string,
    private readonly transport: typeof fetch = fetch,
  ) {}

  lire<T>(chemin: string): Promise<T> {
    return this.executer<T>(chemin, { method: "GET" });
  }

  envoyer<T>(chemin: string, corps?: unknown, version?: number): Promise<T> {
    return this.executer<T>(chemin, { method: "POST", body: JSON.stringify(corps ?? {}), ...siCorrespond(version) });
  }

  remplacer<T>(chemin: string, corps: unknown, version?: number): Promise<T> {
    return this.executer<T>(chemin, { method: "PUT", body: JSON.stringify(corps), ...siCorrespond(version) });
  }

  deposer<T>(chemin: string, contenu: Blob, typeMedia: string): Promise<T> {
    return this.executer<T>(chemin, { method: "POST", body: contenu, headers: { "Content-Type": typeMedia } });
  }

  async supprimer(chemin: string): Promise<void> {
    await this.transmettre(chemin, { method: "DELETE" });
  }

  async telecharger(chemin: string, corps?: unknown): Promise<FichierTelecharge> {
    const reponse = await this.transmettre(chemin, corps === undefined ? { method: "GET" } : { method: "POST", body: JSON.stringify(corps) });
    return { nom: nomDuFichier(reponse.headers.get("Content-Disposition")), contenu: await reponse.blob() };
  }

  async ecouter(chemin: string, surEvenement: (evenement: EvenementFlux) => void, signal: AbortSignal): Promise<void> {
    const reponse = await this.transmettre(chemin, { method: "GET", headers: { Accept: "text/event-stream" }, signal });
    if (reponse.body === null) return;
    const lecteur = reponse.body.pipeThrough(new TextDecoderStream()).getReader();
    let tampon = "";
    for (let morceau = await lecteur.read(); !morceau.done; morceau = await lecteur.read()) {
      const { trames, reste } = decouperTrames(tampon + morceau.value);
      tampon = reste;
      trames.map(lireTrame).forEach((evenement) => { if (evenement !== null) surEvenement(evenement); });
    }
  }

  private async executer<T>(chemin: string, requete: RequestInit): Promise<T> {
    const reponse = await this.transmettre(chemin, requete);
    // Un succès sans corps (204, ou 201 dont l'adresse est dans Location) ne se lit pas comme du JSON.
    const texte = await reponse.text();
    return (texte === "" ? undefined : JSON.parse(texte)) as T;
  }

  private async transmettre(chemin: string, requete: RequestInit): Promise<Response> {
    // Appel détaché : le fetch du navigateur lève « Illegal invocation » s'il est appelé avec ce client pour « this ».
    const transport = this.transport;
    const reponse = await transport(chemin, {
      ...requete,
      // Le type du corps est JSON, sauf pour un dépôt de fichier qui nomme le sien.
      headers: {
        "Content-Type": "application/json",
        ...(requete.headers as Record<string, string> | undefined),
        ...(this.session.estOuverte() ? { Authorization: `Bearer ${this.session.jeton()}` } : {}),
        "Accept-Language": this.langue(),
      },
    });
    if (reponse.status === NON_AUTHENTIFIE) this.session.fermer("expiree");
    if (!reponse.ok) throw await ClientHttpFetch.probleme(reponse);
    return reponse;
  }

  private static async probleme(reponse: Response): Promise<ErreurApi> {
    const probleme = (await reponse.json().catch(() => ({}))) as ProblemeDto;
    const code = probleme.code ?? CODE_INCONNU;
    const attente = reponse.status === TROP_DE_REQUETES ? reessayerDans(reponse.headers.get("Retry-After")) : null;
    if (attente !== null) return new RefusDebit(code, attente);
    return new ErreurApi(reponse.status, code, probleme.erreurs ?? [], conflitDe(probleme));
  }
}
