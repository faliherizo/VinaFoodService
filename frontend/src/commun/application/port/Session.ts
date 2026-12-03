import type { CycleSession } from "./CycleSession";
import type { FournisseurJeton } from "./FournisseurJeton";

/** Session complète de l'onglet : lecture du jeton et cycle d'ouverture et de fermeture. */
export type Session = FournisseurJeton & CycleSession;
