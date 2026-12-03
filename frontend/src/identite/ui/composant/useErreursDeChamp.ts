import { useCallback, useEffect, useRef, type RefObject } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";

interface ErreursDeChamp {
  /** Formulaire dont le premier champ en erreur reçoit le focus. */
  readonly formulaire: RefObject<HTMLFormElement | null>;
  /** Messages traduits des erreurs que l'API a rendues pour ce champ ; aucun s'il n'est pas en cause. */
  readonly messages: (champ: string) => readonly string[];
}

/**
 * Erreurs de validation (400) d'un formulaire de connexion, dites champ par champ (WCAG 3.3.1, 3.3.3) : chaque code renvoyé pour un
 * champ est traduit, et le focus passe au premier champ en erreur pour que la personne corrige sans chercher. `longueur` : longueur
 * minimale du mot de passe, citée par la règle correspondante.
 */
export function useErreursDeChamp(erreur: unknown, longueur?: number): ErreursDeChamp {
  const { t } = useTranslation();
  const formulaire = useRef<HTMLFormElement>(null);
  useEffect(() => {
    if (erreur instanceof ErreurApi && erreur.erreurs.length > 0) {
      formulaire.current?.querySelector<HTMLElement>("[aria-invalid='true']")?.focus();
    }
  }, [erreur]);
  const messages = useCallback((champ: string) => (erreur instanceof ErreurApi ? erreur.erreursDuChamp(champ) : [])
    .map((code) => t(`commun.erreur.${code}`, { longueur, defaultValue: t("commun.erreur.commun.validation.invalide") })),
  [erreur, longueur, t]);
  return { formulaire, messages };
}
