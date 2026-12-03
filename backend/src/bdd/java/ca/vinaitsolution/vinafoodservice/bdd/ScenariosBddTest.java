package ca.vinaitsolution.vinafoodservice.bdd;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.FEATURES_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/**
 * Suite BDD des exigences du client (src/bdd) : fonctionnalités extraites des scénarios Markdown, étapes du paquet
 * {@code ca.vinaitsolution.vinafoodservice.bdd}, rapport HTML et JSON dans {@code target/bdd}.
 */
@Suite
@IncludeEngines("cucumber")
@ConfigurationParameter(key = FEATURES_PROPERTY_NAME, value = "target/bdd/fonctionnalites")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "ca.vinaitsolution.vinafoodservice.bdd")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty, html:target/bdd/rapport.html, json:target/bdd/rapport.json")
class ScenariosBddTest {
}
