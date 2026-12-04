import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { Article, Denree, References } from "../../domaine/modele/Denree";
import { libelleReference, nomFournisseur } from "../../domaine/regle/references";

interface Proprietes {
  readonly denree: Denree;
  readonly references: References;
  /** `null` : aucune écriture permise, le retrait n'est pas proposé. */
  readonly onRetirer: ((article: Article) => void) | null;
}

/** Onglet « Fournisseurs et articles » : chaque article dit son fournisseur, son format et ce que contient son unité de commande. */
export function OngletArticles({ denree, references, onRetirer }: Proprietes) {
  const { t, i18n } = useTranslation();
  if (denree.articles.length === 0) return <p>{t("catalogue.article.aucun")}</p>;
  const unite = (id: string) => libelleReference(references.unites, id, i18n.language);
  return (
    <table>
      <caption>{t("catalogue.article.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("catalogue.article.fournisseur")}</th>
          <th scope="col">{t("catalogue.article.codeProduit")}</th>
          <th scope="col">{t("catalogue.article.format")}</th>
          <th scope="col">{t("catalogue.article.contenance")}</th>
          <th scope="col">{t("catalogue.champ.etat")}</th>
          {onRetirer !== null && <th scope="col">{t("catalogue.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {denree.articles.map((article) => (
          <tr key={article.id}>
            <td>{nomFournisseur(references.fournisseurs, article.fournisseurId)}</td>
            <td>{article.codeProduit}</td>
            <td>{article.format}</td>
            <td>{t("catalogue.conversions.egalite", { unite: unite(article.uniteCommandeId), facteur: formaterNombre(article.facteur, i18n.language),
              principale: unite(denree.unitePrincipaleId) })}</td>
            <td>{t(article.estActif ? "catalogue.etat.actif" : "catalogue.etat.retire")}</td>
            {onRetirer !== null && (
              <td>{article.estActif && <button type="button" onClick={() => onRetirer(article)}>
                {t("catalogue.retraitArticle.bouton", { code: article.codeProduit })}</button>}</td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
