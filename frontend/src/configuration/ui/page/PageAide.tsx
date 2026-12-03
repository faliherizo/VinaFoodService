import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleAide } from "../modale/ModaleAide";

const TOUCHES = ["tab", "majTab", "entree", "echap", "fleches"] as const;

/** Commandes clavier de l'application (aucun raccourci à caractère unique, 2.1.4) et renvoi au guide d'utilisation (B.3). */
function CommandesClavier() {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="titre-clavier">
      <h2 id="titre-clavier">{t("aide.ui.page.clavier")}</h2>
      <ul>{TOUCHES.map((touche) => <li key={touche}>{t(`aide.ui.page.touches.${touche}`)}</li>)}</ul>
      <p>{t("aide.ui.page.guide")}</p>
    </section>
  );
}

/**
 * Aide (MT-11, règle 7, UI-65) : index des aides des seuls écrans permis (clés fournies par le gabarit, même filtre que le menu),
 * recherche par mot du titre, commandes clavier de l'application.
 */
export function PageAide({ cles }: { readonly cles: readonly string[] }) {
  const { t } = useTranslation();
  const [recherche, setRecherche] = useState("");
  const [ouverte, setOuverte] = useState<string | null>(null);
  const titre = (cle: string) => t(`aide.${cle}.titre`);
  const retenues = cles.filter((cle) => titre(cle).toLocaleLowerCase().includes(recherche.trim().toLocaleLowerCase()));
  const chercher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRecherche(valeurDuChamp(new FormData(evenement.currentTarget), "recherche"));
  };
  return (
    <main>
      <h1>{t("aide.ui.page.titre")}</h1>
      <p>{t("aide.ui.page.explication")}</p>
      <form role="search" onSubmit={chercher} aria-label={t("aide.ui.page.recherche")}>
        <label htmlFor="recherche-aide">{t("aide.ui.page.recherche")}</label>
        <input id="recherche-aide" name="recherche" type="search" />
        <button type="submit">{t("aide.ui.page.chercher")}</button>
      </form>
      <section aria-labelledby="titre-aides-ecrans">
        <h2 id="titre-aides-ecrans">{t("aide.ui.page.ecrans")}</h2>
        {retenues.length === 0 && <p role="status">{t("aide.ui.page.aucune")}</p>}
        <ul className="liste-aides">
          {retenues.map((cle) => (
            <li key={cle}>
              <button type="button" onClick={() => { setOuverte(cle); }} aria-label={t("aide.ui.page.lire", { titre: titre(cle) })}>
                {titre(cle)}
              </button>
            </li>
          ))}
        </ul>
      </section>
      <CommandesClavier />
      {ouverte !== null && <ModaleAide cle={ouverte} onFermer={() => { setOuverte(null); }} />}
    </main>
  );
}
