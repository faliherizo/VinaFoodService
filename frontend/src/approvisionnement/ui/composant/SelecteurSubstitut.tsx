import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useSubstituts } from "../../application/cas-utilisation/useReceptions";
import type { ArticleReception, Substitut } from "../../domaine/modele/Reception";
import { ecartPrixSubstitut, estRechercheSubstitut } from "../../domaine/regle/receptions";
import { useFormatMontant } from "./useFormatMontant";

interface Proprietes {
  readonly commandeId: string;
  readonly article: ArticleReception;
  readonly choisi: Substitut | null;
  readonly erreur: unknown;
  readonly onChoisir: (substitut: Substitut | null) => void;
}

/** Résultats de la recherche, annoncés par leur nombre ; chaque article est un bouton nommé par sa denrée, son format et son code. */
function Resultats({ commandeId, recherche, onChoisir }: { readonly commandeId: string; readonly recherche: string;
  readonly onChoisir: (substitut: Substitut) => void }) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  const substituts = useSubstituts(commandeId, recherche);
  if (!estRechercheSubstitut(recherche)) return <p role="status">{t("approvisionnement.reception.substitut.tropCourt")}</p>;
  if (substituts.isError) return <AlerteErreur erreur={substituts.error} />;
  if (!substituts.isSuccess) return <p role="status">{t("commun.chargement")}</p>;
  return (
    <>
      <p role="status">{t("approvisionnement.reception.substitut.resultats", { count: substituts.data.length })}</p>
      {substituts.data.length > 0 && (
        <ul className="resultats-substituts">
          {substituts.data.map((substitut) => (
            <li key={substitut.articleId}>
              <button type="button" onClick={() => onChoisir(substitut)}>
                {t("approvisionnement.reception.substitut.option", { denree: substitut.denree, format: substitut.format,
                  code: substitut.codeProduit, prix: montant(substitut.prix) })}
              </button>
            </li>))}
        </ul>)}
    </>
  );
}

/** Article choisi : denrée, format, prix convenu et écart avec le prix convenu de l'article commandé ; il peut être retiré. */
function SubstitutChoisi({ article, choisi, onRetirer }: { readonly article: ArticleReception; readonly choisi: Substitut;
  readonly onRetirer: () => void }) {
  const { t } = useTranslation();
  const montant = useFormatMontant();
  return (
    <div className="substitut-choisi">
      <p>{t("approvisionnement.reception.substitut.choisi", { denree: choisi.denree, format: choisi.format, code: choisi.codeProduit,
        prix: montant(choisi.prix) })}</p>
      <p>{t("approvisionnement.reception.substitut.ecart", { ecart: montant(ecartPrixSubstitut(article, choisi)),
        prixCommande: montant(article.prix) })}</p>
      <button type="button" onClick={onRetirer}>{t("approvisionnement.reception.substitut.retirer")}</button>
    </div>
  );
}

/**
 * Choix de la denrée livrée à la place, parmi les articles du fournisseur de la commande qui ont un prix en vigueur (VF-91, EF-41) :
 * l'article choisi entre en inventaire sous sa propre denrée. Sans choix, la substitution reste décrite seulement.
 */
export function SelecteurSubstitut({ commandeId, article, choisi, erreur, onChoisir }: Proprietes) {
  const { t } = useTranslation();
  const id = useId();
  const [recherche, setRecherche] = useState("");
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("substitution.articleId") : undefined;
  return (
    <fieldset className="selecteur-substitut" aria-describedby={code === undefined ? undefined : `${id}-erreur`}>
      <legend>{t("approvisionnement.reception.substitut.legende")}</legend>
      {choisi !== null ? <SubstitutChoisi article={article} choisi={choisi} onRetirer={() => onChoisir(null)} /> : (
        <>
          <div className="champ">
            <label htmlFor={id}>{t("approvisionnement.reception.substitut.recherche")}</label>
            <p id={`${id}-aide`}>{t("approvisionnement.reception.substitut.aideRecherche")}</p>
            <input id={id} type="search" value={recherche} aria-describedby={`${id}-aide`}
              onChange={(evenement) => setRecherche(evenement.currentTarget.value)} />
          </div>
          <Resultats commandeId={commandeId} recherche={recherche} onChoisir={onChoisir} />
        </>)}
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </fieldset>
  );
}
