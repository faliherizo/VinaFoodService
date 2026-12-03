import { useEffect, useRef } from "react";
import { useTranslation } from "react-i18next";

interface Proprietes {
  readonly codes: readonly string[];
}

/**
 * Codes de secours (VM-06, CA-10), montrés une seule fois : l'avertissement précède la liste, et le titre reçoit le focus à leur
 * apparition, le formulaire de confirmation disparaissant (WCAG 2.4.3).
 */
export function CodesSecours({ codes }: Proprietes) {
  const { t } = useTranslation();
  const titre = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    titre.current?.focus();
  }, []);
  return (
    <section aria-labelledby="titre-codes-secours">
      <h2 id="titre-codes-secours" ref={titre} tabIndex={-1}>{t("compte.secondFacteur.codes.titre")}</h2>
      <p role="status">{t("compte.secondFacteur.codes.actif")}</p>
      <p className="avertissement"><strong>{t("compte.secondFacteur.codes.avertissement")}</strong></p>
      <ol className="codes-secours">
        {codes.map((code) => <li key={code}><code>{code}</code></li>)}
      </ol>
    </section>
  );
}
