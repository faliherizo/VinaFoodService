import { useEffect } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";

/** Clés des cartes, dans l'ordre d'affichage : le texte vit dans les ressources i18n (`vitrine.*`), jamais ici. */
const FONCTIONS = ["depistage", "alertes", "ligneTemps", "listes", "interventions", "rapports"] as const;
const INDICATEURS = ["consommation", "antibiogrammes", "interventions", "correlations"] as const;
const CONFIANCE = ["hebergement", "loi25", "annuaire", "hl7", "francais", "terminologie"] as const;

/** Une preuve : son terme fort, puis sa précision, dans le même élément de liste. */
function Preuves({ section, cles }: { readonly section: string; readonly cles: readonly string[] }) {
  const { t } = useTranslation();
  return (
    <ul className="vitrine-preuves">
      {cles.map((cle) => (
        <li key={cle}><strong>{t(`vitrine.${section}.${cle}.titre`)}</strong> {t(`vitrine.${section}.${cle}.texte`)}</li>
      ))}
    </ul>
  );
}

function BandeauVitrine() {
  const { t } = useTranslation();
  return (
    <header className="bandeau vitrine-bandeau">
      <p>{t("vitrine.marque")}</p>
      <nav aria-label={t("vitrine.navigation")}>
        <ul className="vitrine-liens">
          <li><a href="#fonctions">{t("vitrine.liens.fonctions")}</a></li>
          <li><a href="#indicateurs">{t("vitrine.liens.indicateurs")}</a></li>
          <li><a href="#confiance">{t("vitrine.liens.confiance")}</a></li>
        </ul>
      </nav>
    </header>
  );
}

function HerosVitrine() {
  const { t } = useTranslation();
  return (
    <section className="vitrine-heros" aria-labelledby="vitrine-titre">
      <h1 id="vitrine-titre">{t("vitrine.heros.titre")}</h1>
      <p className="vitrine-chapeau">{t("vitrine.heros.chapeau")}</p>
      <div className="vitrine-actions">
        <Link className="bouton principal" to="/connexion" data-testid="vitrine-acceder">{t("vitrine.acceder")}</Link>
        <a className="bouton" href="#fonctions">{t("vitrine.decouvrir")}</a>
      </div>
    </section>
  );
}

/**
 * Site vitrine de VinaFoodService, servi par le même client que l'application (route publique, sans session) : présentation du produit
 * et accès à la connexion. Aucune ressource tierce, pour rester sous la politique de sécurité du contenu `self`.
 */
export function PageVitrine() {
  const { t } = useTranslation();
  useEffect(() => { document.title = t("vitrine.titreDocument"); }, [t]);
  return (
    <div className="vitrine" data-testid="vitrine-root">
      <a className="lien-evitement" href="#contenu-vitrine">{t("application.allerAuContenu")}</a>
      <BandeauVitrine />
      <main id="contenu-vitrine" tabIndex={-1}>
        <HerosVitrine />
        <section id="fonctions" aria-labelledby="fonctions-titre">
          <h2 id="fonctions-titre">{t("vitrine.fonctions.titre")}</h2>
          <ul className="vitrine-cartes">
            {FONCTIONS.map((cle) => (
              <li key={cle}><h3>{t(`vitrine.fonctions.${cle}.titre`)}</h3><p>{t(`vitrine.fonctions.${cle}.texte`)}</p></li>
            ))}
          </ul>
        </section>
        <section id="indicateurs" aria-labelledby="indicateurs-titre">
          <h2 id="indicateurs-titre">{t("vitrine.indicateurs.titre")}</h2>
          <Preuves section="indicateurs" cles={INDICATEURS} />
        </section>
        <section id="confiance" aria-labelledby="confiance-titre">
          <h2 id="confiance-titre">{t("vitrine.confiance.titre")}</h2>
          <Preuves section="confiance" cles={CONFIANCE} />
        </section>
      </main>
      <footer className="vitrine-pied"><p>{t("vitrine.pied")}</p></footer>
    </div>
  );
}
