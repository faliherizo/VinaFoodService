import { FileSynchronisation } from "../synchronisation/application/cas-utilisation/useFileSynchronisation";
import { ReseauFactice } from "./ReseauFactice";
import { SessionFactice } from "./SessionFactice";
import { StockageMemoire } from "./StockageMemoire";
import { SynchronisationMemoire } from "./SynchronisationMemoire";

/** File de synchronisation de test : serveur, stockage par tenant, réseau et session factices, clés et horloge déterministes. */
export function fileDeTest(options: { readonly enLigne?: boolean; readonly session?: SessionFactice;
  readonly gateway?: SynchronisationMemoire } = {}) {
  const gateway = options.gateway ?? new SynchronisationMemoire();
  const stockages = new Map<string, StockageMemoire>();
  const reseau = new ReseauFactice(options.enLigne ?? true);
  const session = options.session
    ?? new SessionFactice({ jeton: "jeton-test", locataire: "tenant-a", portee: "locataire", permissionsPlateforme: [] });
  let compteur = 0;
  const file = new FileSynchronisation({
    gateway,
    stockage: (locataire) => {
      const stockage = stockages.get(locataire) ?? new StockageMemoire();
      stockages.set(locataire, stockage);
      return stockage;
    },
    reseau,
    session,
    outils: { cle: () => { compteur += 1; return `op-${String(compteur)}`; }, maintenant: () => new Date("2026-12-05T12:00:00Z") },
  });
  const stockage = (locataire = "tenant-a") => {
    const existant = stockages.get(locataire) ?? new StockageMemoire();
    stockages.set(locataire, existant);
    return existant;
  };
  return { file, gateway, reseau, session, stockage };
}
