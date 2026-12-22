import { focusManager, onlineManager, useQueryClient } from "@tanstack/react-query";
import { useEffect, useSyncExternalStore } from "react";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import { RefusDebit } from "../../../commun/domaine/erreur/ErreursApi";
import { attenteReconnexion } from "../../domaine/regle/reconnexion";
import type { PilotageGateway } from "../port/PilotageGateway";
import { clesPilotage } from "../cle/clesPilotage";
import { usePilotageGateway } from "./usePilotageGateway";

function abonnerPage(ecouteur: () => void): () => void {
  const desabonnerFocus = focusManager.subscribe(ecouteur);
  const desabonnerReseau = onlineManager.subscribe(ecouteur);
  return () => { desabonnerFocus(); desabonnerReseau(); };
}

function pageActive(): boolean {
  return focusManager.isFocused() && onlineManager.isOnline();
}

/** Délai imposé par le serveur à la prochaine ouverture (`Retry-After` d'un refus pour débit), s'il y en a un. */
function delaiImpose(fin: unknown): number | null {
  return fin instanceof RefusDebit ? fin.reessayerDansMs : null;
}

/**
 * Tient le flux ouvert jusqu'à `signal` : chaque nombre reçu remet les tentatives à zéro ; à chaque fin du flux (fin normale à
 * l'échéance du serveur, coupure, refus), une nouvelle ouverture suit une attente croissante (`attenteReconnexion`), jamais plus
 * courte que le `Retry-After` d'un refus.
 */
function suivre(gateway: PilotageGateway, surNombre: (nombre: number) => void, aleatoire: () => number, signal: AbortSignal): void {
  let tentative = 0;
  let minuterie: ReturnType<typeof setTimeout> | undefined;
  const reprendre = (fin?: unknown): void => {
    if (signal.aborted) return;
    minuterie = setTimeout(ouvrir, attenteReconnexion(tentative, aleatoire(), delaiImpose(fin)));
    tentative++;
  };
  const ouvrir = (): void => {
    gateway.suivreAvisNonLus((nombre) => { tentative = 0; surNombre(nombre); }, signal).then(() => { reprendre(); }, reprendre);
  };
  signal.addEventListener("abort", () => { clearTimeout(minuterie); });
  ouvrir();
}

/**
 * Compteur de mes avis non lus poussé par le serveur (VF-77, ADR 0194) : tant que la page est visible et en ligne, un flux
 * range chaque nombre reçu sous la clé du compteur, préfixée du tenant. Le flux est fermé quand la page est cachée, hors ligne
 * ou démontée ; la relecture périodique de `useAvisNonLus` reste la source de vérité quand le flux manque. `aleatoire` étale
 * les reconnexions (injecté pour les essais).
 */
export function useFluxAvisNonLus(aleatoire: () => number = Math.random): void {
  const gateway = usePilotageGateway();
  const locataire = useSession().locataire();
  const client = useQueryClient();
  const actif = useSyncExternalStore(abonnerPage, pageActive);
  useEffect(() => {
    if (!actif) return undefined;
    const controleur = new AbortController();
    suivre(gateway, (nombre) => { client.setQueryData(clesPilotage.avisNonLus(locataire), nombre); }, aleatoire, controleur.signal);
    return () => { controleur.abort(); };
  }, [actif, gateway, locataire, client, aleatoire]);
}
