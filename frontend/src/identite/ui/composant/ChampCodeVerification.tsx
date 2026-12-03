import { useEffect, useId, useRef, useState } from "react";
import { useTranslation } from "react-i18next";

interface Proprietes {
  /** Messages traduits des refus du code ; aucun : le champ n'est pas en cause. */
  readonly erreurs: readonly string[];
  /** Dernier refus : le champ reçoit le focus à chacun, pour que la personne corrige sans chercher. */
  readonly erreur: unknown;
  /** Focus dès l'apparition (étape du second facteur) ; à l'enrôlement, la clé et le code QR se lisent d'abord. */
  readonly estFocusInitial: boolean;
  /**
   * Un code de secours (lettres et chiffres) est-il admis ? Oui à la connexion : clavier texte, sans quoi un téléphone ne proposerait
   * que des chiffres ; non à l'enrôlement (seule l'application le prouve) : clavier numérique.
   */
  readonly estCodeDeSecoursAdmis: boolean;
}

/**
 * Code de vérification (VM-06) : clavier adapté au code attendu, autoremplissage du code à usage unique (WCAG 1.3.5), collage permis (3.3.8) et
 * aucune longueur imposée, un code de secours étant plus long. L'aide est toujours liée au champ ; un refus est dit sous lui, lié,
 * signalé (`aria-invalid`) et annoncé (`role="alert"`, 3.3.1).
 */
export function ChampCodeVerification({ erreurs, erreur, estFocusInitial, estCodeDeSecoursAdmis }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const champ = useRef<HTMLInputElement>(null);
  const [estFocusVoulu] = useState(estFocusInitial);
  useEffect(() => {
    if (estFocusVoulu || erreur !== null) champ.current?.focus();
  }, [erreur, estFocusVoulu]);
  const descriptions = [`${id}-aide`, ...(erreurs.length > 0 ? [`${id}-erreur`] : [])].join(" ");
  return (
    <div className="champ">
      <label htmlFor={id}>{t("connexion.secondFacteur.code")}</label>
      <p id={`${id}-aide`}>{t("connexion.secondFacteur.aide")}</p>
      <input ref={champ} id={id} name="code" type="text" inputMode={estCodeDeSecoursAdmis ? "text" : "numeric"}
        autoComplete="one-time-code" autoCapitalize="none" autoCorrect="off" spellCheck={false} required aria-describedby={descriptions} aria-invalid={erreurs.length > 0} />
      {erreurs.length > 0 && (
        <div id={`${id}-erreur`} role="alert" className="erreur-champ">
          {erreurs.map((message) => <p key={message}>{message}</p>)}
        </div>
      )}
    </div>
  );
}
