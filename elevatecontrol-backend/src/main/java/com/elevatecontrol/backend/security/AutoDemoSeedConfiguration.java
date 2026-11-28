package com.elevatecontrol.backend.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import com.elevatecontrol.backend.support.StartupRunner;

/**
 * Carrega exclusivamente os dados FICTICIOS de scripts/sql/01, 02 e 03.
 * Os scripts sao incorporados ao classpath pelo Maven (demo-sql/) para funcionar
 * tanto no STS quanto no JAR. O script 00 (DROP DATABASE) NUNCA e utilizado.
 */
@Configuration
public class AutoDemoSeedConfiguration {
    private static final Logger log = LoggerFactory.getLogger(AutoDemoSeedConfiguration.class);
    private static final String LOCK_NAME = "elevatecontrol_auto_demo_seed_v08";
    private static final String DATABASE = "elevatecontrol";
    private static final List<String> SCRIPTS = List.of(
        "01_CADASTROS_DEMO.sql", "02_CHAMADOS_DEMO.sql", "03_VISITAS_RELATORIOS_DEMO.sql"
    );
    private static final List<String> DATA_TABLES = List.of(
        "clientes", "predios", "elevadores", "chamados", "checklists"
    );

    @Bean
    // StartupRunner(100) executa APOS StartupRunner(0) do BootstrapAdmin.
    @ConditionalOnProperty(prefix = "app.demo", name = "auto-seed", havingValue = "true")
    ApplicationRunner autoDemoSeedRunner(DataSource dataSource, Environment environment) {
        return new StartupRunner(100, args -> {
            if (environment.acceptsProfiles(Profiles.of("demo", "prod"))) {
                throw new IllegalStateException(
                    "DEMO_AUTO_SEED nao pode ser usado com perfis Spring 'demo' ou 'prod'. " +
                    "Use somente um banco local de testes, com o perfil padrao.");
            }
            populateDatabase(dataSource);
        });
    }

    private static void populateDatabase(DataSource dataSource) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            String actualDatabase = connection.getCatalog();
            if (!DATABASE.equalsIgnoreCase(actualDatabase)) {
                throw new IllegalStateException(
                    "Carga de demonstracao cancelada: a conexao atual nao aponta para '" + DATABASE + "'.");
            }
            String jdbcUrl = connection.getMetaData().getURL().toLowerCase(Locale.ROOT);
            if (!isLocalElevateControl(jdbcUrl)) {
                throw new IllegalStateException(
                    "Carga de demonstracao permitida somente em MySQL local " +
                    "(localhost/127.0.0.1), banco elevatecontrol.");
            }

            // Impede duas instancias do backend de carregar o mesmo banco simultaneamente.
            acquireDatabaseLock(connection);
            try {
                if (count(connection, "usuarios", "perfil = 'admin' AND ativo = TRUE") == 0) {
                    throw new IllegalStateException(
                        "Administrador inicial nao encontrado. Configure BOOTSTRAP_ADMIN_PASSWORD " +
                        "e inicie o backend novamente.");
                }
                long existing = count(connection, "usuarios", "perfil <> 'admin'");
                for (String table : DATA_TABLES) {
                    existing += count(connection, table, null);
                }
                if (existing != 0) {
                    log.info("DEMO_AUTO_SEED ativo, mas o banco ja possui {} registros operacionais. " +
                             "Nenhum script foi executado nem dado existente alterado.", existing);
                    return;
                }

                // Os scripts fornecidos possuem USE/START TRANSACTION/COMMIT para uso manual.
                // Removemos esses comandos apenas EM MEMORIA e controlamos uma unica transacao
                // JDBC para que 01, 02 e 03 sejam confirmados juntos ou revertidos juntos.
                boolean previousAutoCommit = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    for (String file : SCRIPTS) {
                        ClassPathResource resource = new ClassPathResource("demo-sql/" + file);
                        String sql;
                        try (InputStream in = resource.getInputStream()) {
                            sql = prepareDemoSql(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                        }
                        ScriptUtils.executeSqlScript(connection,
                            new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8), file));
                        log.info("Script de demonstracao preparado: {}", file);
                    }
                    connection.commit();
                    log.info("Dados ficticios carregados com sucesso: 4 clientes, 6 predios, " +
                             "10 elevadores, 7 usuarios, 11 chamados e 4 checklists.");
                } catch (Exception failure) {
                    try { connection.rollback(); }
                    catch (SQLException rollbackError) { failure.addSuppressed(rollbackError); }
                    throw new IllegalStateException(
                        "Falha ao carregar dados de demonstracao. A transacao foi revertida; " +
                        "verifique os scripts e o log anterior.", failure);
                } finally {
                    connection.setAutoCommit(previousAutoCommit);
                }
            } finally {
                releaseDatabaseLock(connection);
            }
        }
    }

    static boolean isLocalElevateControl(String jdbcUrl) {
        // Evita dados de teste em servidores remotos ou em outro banco.
        return jdbcUrl != null && jdbcUrl.matches(
            "^jdbc:mysql://(?:localhost|127\\.0\\.0\\.1)(?::[0-9]+)?/elevatecontrol(?:\\?.*)?$");
    }

    static String prepareDemoSql(String original) throws IOException {
        StringBuilder sql = new StringBuilder();
        for (String line : original.replace("\uFEFF", "").lines().toList()) {
            String trimmed = line.trim();
            if (trimmed.matches("(?i)USE\\s+elevatecontrol\\s*;")
                 || trimmed.matches("(?i)SET\\s+NAMES\\s+utf8mb4\\s*;")
                 || trimmed.matches("(?i)START\\s+TRANSACTION\\s*;")
                 || trimmed.matches("(?i)COMMIT\\s*;")) {
                continue;
            }
            // Falha fechada para comandos inesperados de controle de transacao/banco.
            if (trimmed.matches("(?i)(USE|START\\s+TRANSACTION|COMMIT|ROLLBACK|SET\\s+AUTOCOMMIT).*")) {
                throw new IOException("Diretiva SQL nao permitida na carga automatica: " + trimmed);
            }
            sql.append(line).append('\n');
        }
        String prepared = sql.toString();
        if (prepared.matches("(?is).*\\b(?:DROP|TRUNCATE|DELETE\\s+FROM)\\b.*")) {
            throw new IOException("Script de demonstracao contem operacao destrutiva inesperada.");
        }
        return prepared;
    }

    private static void acquireDatabaseLock(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT GET_LOCK(?, 10)")) {
            ps.setString(1, LOCK_NAME);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getInt(1) != 1) {
                    throw new IllegalStateException(
                        "Nao foi possivel obter bloqueio exclusivo para carga demonstrativa. " +
                        "Aguarde outra inicializacao terminar e tente novamente.");
                }
            }
        }
    }

    private static void releaseDatabaseLock(Connection c) {
        try (PreparedStatement ps = c.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            ps.setString(1, LOCK_NAME);
            ps.executeQuery().close();
        } catch (SQLException e) {
            log.warn("Falha ao liberar bloqueio da carga demo; sera liberado ao fechar a conexao.");
        }
    }

    private static long count(Connection c, String table, String where) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + table + (where == null ? "" : " WHERE " + where);
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
