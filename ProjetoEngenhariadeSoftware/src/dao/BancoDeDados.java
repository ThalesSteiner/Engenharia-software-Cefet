package dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

final class BancoDeDados {
    private static final String[] TABELAS = {
            """
            CREATE TABLE IF NOT EXISTS filial (
                cnpj          TEXT PRIMARY KEY,
                endereco      TEXT NOT NULL,
                principal     INTEGER NOT NULL DEFAULT 0,
                gerente_cpf   TEXT,
                gerente_nome  TEXT
            )""",
            """
            CREATE TABLE IF NOT EXISTS carro (
                chassi              TEXT PRIMARY KEY,
                placa               TEXT NOT NULL UNIQUE,
                cor                 TEXT,
                modelo              TEXT NOT NULL,
                ano                 INTEGER NOT NULL,
                marca               TEXT,
                grupo               TEXT NOT NULL CHECK (grupo IN ('A', 'B', 'C')),
                estado              TEXT NOT NULL DEFAULT 'DISPONIVEL',
                filial_cnpj         TEXT REFERENCES filial(cnpj),
                quilometragem       INTEGER NOT NULL DEFAULT 0,
                km_ultima_revisao   INTEGER NOT NULL DEFAULT 0,
                data_ultima_revisao TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS motorista (
                cpf               TEXT PRIMARY KEY,
                nome              TEXT NOT NULL,
                cnh               TEXT NOT NULL UNIQUE,
                data_nascimento   TEXT,
                data_emissao_cnh  TEXT,
                data_validade_cnh TEXT,
                numero_cartao     TEXT
            )""",
            """
            CREATE TABLE IF NOT EXISTS cliente (
                cpf           TEXT PRIMARY KEY,
                nome          TEXT NOT NULL,
                numero_cartao TEXT,
                id            TEXT NOT NULL UNIQUE,
                senha         TEXT NOT NULL,
                email         TEXT NOT NULL,
                motorista_cpf TEXT NOT NULL REFERENCES motorista(cpf),
                bloqueado     INTEGER NOT NULL DEFAULT 0
            )""",
            """
            CREATE TABLE IF NOT EXISTS funcionario (
                cpf           TEXT PRIMARY KEY,
                nome          TEXT NOT NULL,
                numero_cartao TEXT,
                id            TEXT NOT NULL UNIQUE,
                senha         TEXT NOT NULL,
                email         TEXT NOT NULL,
                cargo         TEXT,
                endereco      TEXT,
                salario       REAL NOT NULL DEFAULT 0,
                filial_cnpj   TEXT REFERENCES filial(cnpj)
            )""",
            """
            CREATE TABLE IF NOT EXISTS tarifa (
                grupo        TEXT PRIMARY KEY CHECK (grupo IN ('A', 'B', 'C')),
                valor_diaria REAL NOT NULL CHECK (valor_diaria > 0)
            )""",
            """
            CREATE TABLE IF NOT EXISTS reserva (
                id             INTEGER PRIMARY KEY AUTOINCREMENT,
                cliente_cpf    TEXT NOT NULL REFERENCES cliente(cpf),
                carro_chassi   TEXT REFERENCES carro(chassi),
                grupo          TEXT NOT NULL,
                data_retirada  TEXT NOT NULL,
                data_devolucao TEXT NOT NULL,
                km_previstos   INTEGER NOT NULL,
                valor          REAL NOT NULL,
                status         TEXT NOT NULL,
                criada_em      TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS contrato (
                id              INTEGER PRIMARY KEY AUTOINCREMENT,
                reserva_id      INTEGER NOT NULL REFERENCES reserva(id),
                nome            TEXT NOT NULL,
                cpf             TEXT NOT NULL,
                cnpj            TEXT,
                periodo_dias    INTEGER NOT NULL,
                carro_chassi    TEXT NOT NULL REFERENCES carro(chassi),
                valor           REAL NOT NULL,
                forma_pagamento TEXT NOT NULL,
                ativo           INTEGER NOT NULL DEFAULT 1
            )""",
            """
            CREATE TABLE IF NOT EXISTS nfs (
                id              INTEGER PRIMARY KEY AUTOINCREMENT,
                reserva_id      INTEGER NOT NULL REFERENCES reserva(id),
                cpf             TEXT NOT NULL,
                cnpj            TEXT,
                valor           REAL NOT NULL,
                banco           TEXT,
                forma_pagamento TEXT NOT NULL,
                data            TEXT NOT NULL
            )"""
    };

    private BancoDeDados() {
    }

    static void preparar(Connection c, boolean postgres) throws SQLException {
        try (Statement st = c.createStatement()) {
            for (String sql : TABELAS) {
                st.execute(postgres ? paraPostgres(sql) : sql);
            }
            if (vazia(st, "filial")) {
                popular(st);
            }
        }
    }

    static String paraPostgres(String sql) {
        return sql.replace("INTEGER PRIMARY KEY AUTOINCREMENT", "SERIAL PRIMARY KEY")
                .replace(" REAL ", " DOUBLE PRECISION ");
    }

    private static boolean vazia(Statement st, String tabela) throws SQLException {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabela)) {
            return rs.next() && rs.getInt(1) == 0;
        }
    }

    private static void popular(Statement st) throws SQLException {
        String hoje = LocalDate.now().toString();
        st.execute("INSERT INTO filial VALUES ('11.111.111/0001-11', 'Av. Maracanã, 229 - Rio de Janeiro', 1, '000.000.000-00', 'Administrador')");
        st.execute("INSERT INTO filial VALUES ('22.222.222/0001-22', 'Av. das Américas, 500 - Rio de Janeiro', 0, '000.000.000-00', 'Administrador')");
        st.execute("INSERT INTO funcionario VALUES ('000.000.000-00', 'Administrador', NULL, 'adm', 'adm', 'adm@voce-aluga.com', 'Gerente', 'Av. Maracanã, 229', 5000, '11.111.111/0001-11')");
        st.execute("INSERT INTO tarifa VALUES ('A', 120.0), ('B', 180.0), ('C', 260.0)");
        String[][] carros = {
                {"9BWZZZ377VT004251", "ABC1D23", "Branco", "Onix", "2023", "Chevrolet", "A"},
                {"9BWZZZ377VT004252", "ABC2D34", "Prata", "HB20", "2022", "Hyundai", "A"},
                {"9BWZZZ377VT004253", "ABC3D45", "Preto", "Corolla", "2023", "Toyota", "B"},
                {"9BWZZZ377VT004254", "ABC4D56", "Cinza", "Civic", "2022", "Honda", "B"},
                {"9BWZZZ377VT004255", "ABC5D67", "Preto", "Compass", "2024", "Jeep", "C"},
                {"9BWZZZ377VT004256", "ABC6D78", "Branco", "SW4", "2023", "Toyota", "C"},
        };
        for (String[] c : carros) {
            st.execute("INSERT INTO carro (chassi, placa, cor, modelo, ano, marca, grupo, estado, filial_cnpj,"
                    + " quilometragem, km_ultima_revisao, data_ultima_revisao) VALUES ('"
                    + c[0] + "', '" + c[1] + "', '" + c[2] + "', '" + c[3] + "', " + c[4] + ", '" + c[5] + "', '"
                    + c[6] + "', 'DISPONIVEL', '11.111.111/0001-11', 0, 0, '" + hoje + "')");
        }
    }
}
