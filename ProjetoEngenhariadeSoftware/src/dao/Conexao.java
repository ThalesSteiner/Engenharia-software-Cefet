package dao;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class Conexao implements AutoCloseable {
    public static final String ARQUIVO_PADRAO = "locadora.db";
    public static final String ARQUIVO_CONFIG = ".env";

    private static final long OCIOSO_MS = 30_000;

    private final String url;
    private final boolean postgres;
    private final String descricao;
    private Connection connection;
    private long ultimoUso;

    public Conexao() {
        this(urlConfigurada());
    }

    public Conexao(String destino) {
        this.url = paraJdbc(destino);
        this.postgres = url.startsWith("jdbc:postgresql:");
        this.descricao = postgres ? "PostgreSQL em " + host(url) : "SQLite (" + destino + ")";
        try {
            connection = abrir();
            BancoDeDados.preparar(connection, postgres);
        } catch (SQLException e) {
            throw new BancoException("Não foi possível conectar ao banco " + descricao + ": " + e.getMessage(), e);
        }
        ultimoUso = System.currentTimeMillis();
    }

    private Connection abrir() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        if (!postgres) {
            try (Statement st = c.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
        }
        return c;
    }

    public synchronized Connection get() {
        long agora = System.currentTimeMillis();
        if (postgres && agora - ultimoUso > OCIOSO_MS && !valida()) {
            try {
                connection.close();
            } catch (SQLException ignorada) {
            }
            try {
                connection = abrir();
            } catch (SQLException e) {
                throw new BancoException("Não foi possível reconectar ao banco " + descricao + ": " + e.getMessage(), e);
            }
        }
        ultimoUso = agora;
        return connection;
    }

    private boolean valida() {
        try {
            return connection.isValid(5);
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean isPostgres() {
        return postgres;
    }

    public String getDescricao() {
        return descricao;
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new BancoException("Erro ao fechar o banco", e);
        }
    }

    static String urlConfigurada() {
        String env = System.getenv("DB_URL");
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        Path config = Path.of(ARQUIVO_CONFIG);
        if (Files.exists(config)) {
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(config)) {
                p.load(in);
            } catch (IOException e) {
                throw new BancoException("Não foi possível ler " + ARQUIVO_CONFIG, e);
            }
            String url = p.getProperty("DB_URL");
            if (url != null && !url.isBlank()) {
                return url.trim().replaceAll("^[\"']|[\"']$", "");
            }
        }
        return ARQUIVO_PADRAO;
    }

    static String paraJdbc(String destino) {
        String d = destino.trim();
        if (d.startsWith("jdbc:")) {
            return d;
        }
        if (d.startsWith("postgresql://") || d.startsWith("postgres://")) {
            URI uri = URI.create(d);
            StringBuilder url = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
            if (uri.getPort() > 0) {
                url.append(':').append(uri.getPort());
            }
            url.append(uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/postgres" : uri.getRawPath());
            String query = uri.getRawQuery();
            url.append('?').append(query == null || query.isEmpty() ? "sslmode=require" : query);
            String userInfo = uri.getRawUserInfo();
            if (userInfo != null) {
                String[] partes = userInfo.split(":", 2);
                url.append("&user=").append(partes[0]);
                if (partes.length > 1) {
                    url.append("&password=").append(partes[1]);
                }
            }
            return url.toString();
        }
        return "jdbc:sqlite:" + d;
    }

    private static String host(String jdbcUrl) {
        String semPrefixo = jdbcUrl.substring("jdbc:postgresql://".length());
        int fim = semPrefixo.indexOf('/');
        return URLDecoder.decode(fim < 0 ? semPrefixo : semPrefixo.substring(0, fim), StandardCharsets.UTF_8);
    }
}
