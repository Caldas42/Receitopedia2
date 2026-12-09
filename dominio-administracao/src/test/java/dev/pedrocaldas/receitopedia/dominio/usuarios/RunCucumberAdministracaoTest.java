package dev.pedrocaldas.receitopedia.dominio.usuarios;

import static io.cucumber.core.options.Constants.PLUGIN_PROPERTY_NAME;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

@Suite
@IncludeEngines("cucumber")
@SelectPackages({
    "dev.pedrocaldas.receitopedia.dominio.usuarios",
    "dev.pedrocaldas.receitopedia.dominio.pessoas",
    "dev.pedrocaldas.receitopedia.dominio.denuncias"
})
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty")
public class RunCucumberAdministracaoTest {
}
