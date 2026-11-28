package com.elevatecontrol.backend.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import static org.junit.jupiter.api.Assertions.*;

/** Verifica ativacao segura e a preparacao nao destrutiva dos SQLs do projeto. */
class AutoDemoSeedConfigurationTest {
    @Test
    void admiteSomenteBancoLocalElevatecontrol() {
        assertTrue(AutoDemoSeedConfiguration.isLocalElevateControl(
            "jdbc:mysql://localhost:3306/elevatecontrol?useUnicode=true"));
        assertTrue(AutoDemoSeedConfiguration.isLocalElevateControl(
            "jdbc:mysql://127.0.0.1/elevatecontrol"));
        assertFalse(AutoDemoSeedConfiguration.isLocalElevateControl(
            "jdbc:mysql://meu-servidor:3306/elevatecontrol"));
        assertFalse(AutoDemoSeedConfiguration.isLocalElevateControl(
            "jdbc:mysql://localhost:3306/producao"));
    }

    @Test
    void removeComandosDeTransacaoSemAlterarDados() throws Exception {
        String sql = "-- exemplo\nUSE elevatecontrol;\nSET NAMES utf8mb4;\n" +
                     "START TRANSACTION;\nINSERT INTO clientes (id) VALUES ('CLI-TESTE');\nCOMMIT;\n";
        String preparado = AutoDemoSeedConfiguration.prepareDemoSql(sql);
        assertTrue(preparado.contains("INSERT INTO clientes"));
        assertFalse(preparado.contains("START TRANSACTION"));
        assertFalse(preparado.contains("COMMIT;"));
        assertFalse(preparado.contains("USE elevatecontrol;"));
        assertFalse(preparado.contains("SET NAMES utf8mb4;"));
    }

    @Test
    void rejeitaComandosDestrutivosInesperados() {
        assertThrows(IOException.class, () -> AutoDemoSeedConfiguration.prepareDemoSql(
            "DROP DATABASE elevatecontrol;"));
        assertThrows(IOException.class, () -> AutoDemoSeedConfiguration.prepareDemoSql(
            "TRUNCATE TABLE chamados;"));
        assertThrows(IOException.class, () -> AutoDemoSeedConfiguration.prepareDemoSql(
            "ROLLBACK;"));
    }

    @Test
    void osTresScriptsEstaoNoClasspathEContemSomenteInsercoes() throws Exception {
        for (String nome : List.of("01_CADASTROS_DEMO.sql", "02_CHAMADOS_DEMO.sql",
                                    "03_VISITAS_RELATORIOS_DEMO.sql")) {
            var recurso = new ClassPathResource("demo-sql/" + nome);
            assertTrue(recurso.exists(), "Recurso nao empacotado pelo Maven: " + nome);
            String original;
            try (var entrada = recurso.getInputStream()) {
                original = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
            }
            String preparado = AutoDemoSeedConfiguration.prepareDemoSql(original);
            assertTrue(preparado.contains("INSERT INTO"), nome);
            assertFalse(preparado.matches("(?is).*\\bDROP\\b.*"), nome);
            assertFalse(preparado.contains("START TRANSACTION"), nome);
        }
    }
}
