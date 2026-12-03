import { useId } from "react";

interface Proprietes {
  readonly libelle: string;
  readonly nom: string;
  /** Jeton d'autoremplissage (« off » pour un code d'organisation, que rien ne doit deviner) : le gestionnaire de mots de passe reconnaît le champ (WCAG 1.3.5, ASVS V6.2.7). */
  readonly autocomplete: "off" | "username" | "current-password" | "new-password";
  readonly valeurInitiale?: string | undefined;
  /** Identifiants des textes qui décrivent le champ (règles annoncées, erreur). */
  readonly decritPar?: string | undefined;
  readonly estInvalide?: boolean;
  /** Messages des erreurs renvoyées par l'API pour ce champ, déjà traduits ; affichés sous le champ, qu'ils décrivent. */
  readonly erreurs?: readonly string[];
  /** Valeur du champ quand il perd le focus (le code d'organisation fait relire les modes de connexion proposés). */
  readonly onQuitter?: (valeur: string) => void;
}

/**
 * Champ des écrans de connexion, libellé lié : un mot de passe est masqué, mais le collage n'est jamais bloqué (WCAG 3.3.8) ; aucune
 * correction ni majuscule automatique ne vient altérer un identifiant ou un code. Une erreur du champ est dite sous lui, reliée par
 * `aria-describedby` et signalée par `aria-invalid` (WCAG 3.3.1, 3.3.3).
 */
export function ChampConnexion({ libelle, nom, autocomplete, valeurInitiale, decritPar, estInvalide = false, erreurs = [],
  onQuitter }: Proprietes) {
  const id = useId();
  const estSecret = autocomplete === "current-password" || autocomplete === "new-password";
  const idErreur = `${id}-erreur`;
  const descriptions = [decritPar, erreurs.length > 0 ? idErreur : undefined].filter((description) => description !== undefined);
  return (
    <div className="champ">
      <label htmlFor={id}>{libelle}</label>
      <input id={id} name={nom} type={estSecret ? "password" : "text"} autoComplete={autocomplete} autoCapitalize="none"
        autoCorrect="off" spellCheck={false} required defaultValue={valeurInitiale}
        onBlur={(evenement) => onQuitter?.(evenement.currentTarget.value)}
        aria-describedby={descriptions.length > 0 ? descriptions.join(" ") : undefined} aria-invalid={estInvalide || erreurs.length > 0} />
      {erreurs.length > 0 && (
        <ul id={idErreur} className="erreur-champ">
          {erreurs.map((message) => <li key={message}>{message}</li>)}
        </ul>
      )}
    </div>
  );
}
