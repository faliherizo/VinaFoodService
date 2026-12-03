import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { ContenuAide } from "../composant/ContenuAide";

interface Proprietes {
  readonly cle: string;
  readonly onFermer: () => void;
}

/** Aide de l'écran courant en modale native (MT-11, règle 2) : le contenu de l'écran reste en place ; Échap ferme. */
export function ModaleAide({ cle, onFermer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <ModaleDialogue titre={t("aide.ui.titreModale", { titre: t(`aide.${cle}.titre`) })} onFermer={onFermer}>
      <ContenuAide cle={cle} />
      <p><Link to="/aide" onClick={onFermer}>{t("aide.ui.toutes")}</Link></p>
    </ModaleDialogue>
  );
}
