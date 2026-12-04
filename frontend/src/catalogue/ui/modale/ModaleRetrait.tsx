import { useTranslation } from "react-i18next";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRetirerArticle, useRetirerDenree } from "../../application/cas-utilisation/useCatalogue";
import type { Article, Denree } from "../../domaine/modele/Denree";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly denree: Denree;
  /** L'article à retirer ; absent : c'est la denrée qui est retirée du catalogue. */
  readonly article?: Article;
  readonly onFermer: () => void;
}

/**
 * Confirmation d'un retrait (action destructrice) : la denrée ou l'article restent lus par les données qui les citent, mais ne se
 * proposent plus. Le retrait porte la version lue (ADR 0040).
 */
export function ModaleRetrait({ denree, article, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const retraitDenree = useRetirerDenree(denree.id);
  const retraitArticle = useRetirerArticle(denree.id);
  const retrait = article === undefined ? retraitDenree : retraitArticle;
  const cle = article === undefined ? "catalogue.retrait" : "catalogue.retraitArticle";
  const confirmer = () => {
    if (article === undefined) retraitDenree.mutate({ version: denree.version, saisie: null }, { onSuccess: onFermer });
    else retraitArticle.mutate({ version: denree.version, saisie: article.id }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t(`${cle}.titre`, { nom: article?.codeProduit ?? denree.nom })} onFermer={onFermer}>
      {retrait.isError && <AlerteEcriture erreur={retrait.error} denreeId={denree.id} onRechargee={retrait.reset} />}
      <p>{t(`${cle}.message`, { nom: denree.nom, code: article?.codeProduit })}</p>
      <div className="actions">
        <button type="button" className="destructeur" disabled={retrait.isPending} onClick={confirmer}>{t(`${cle}.confirmer`)}</button>
      </div>
    </ModaleDialogue>
  );
}
