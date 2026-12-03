import { useTranslation } from "react-i18next";
import { REGLES_MOT_DE_PASSE } from "../../domaine/regle/motDePasse";

interface Proprietes {
  /** Identifiant référencé par `aria-describedby` des champs de saisie. */
  readonly id: string;
  readonly longueurMinimale: number;
}

/** Règles du mot de passe annoncées avant la saisie (DV-4.6, WCAG 3.3.2), longueur minimale lue dans la politique du tenant. */
export function ReglesMotDePasse({ id, longueurMinimale }: Proprietes) {
  const { t } = useTranslation();
  return (
    <div id={id}>
      <p>{t("connexion.reinitialisation.regles")}</p>
      <ul>
        {REGLES_MOT_DE_PASSE.map((regle) => (
          <li key={regle}>{t(`connexion.reinitialisation.regle.${regle}`, { longueur: longueurMinimale })}</li>
        ))}
      </ul>
    </div>
  );
}
