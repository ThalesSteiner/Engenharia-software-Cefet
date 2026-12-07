package dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import model.Carro;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConexaoTest {
    @TempDir
    Path pasta;

    private static int contar(Conexao c, String tabela) throws SQLException {
        try (Statement st = c.get().createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + tabela)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void criaTabelasEDadosIniciaisUmaUnicaVez() throws SQLException {
        String arquivo = pasta.resolve("teste.db").toString();
        try (Conexao c = new Conexao(arquivo)) {
            assertEquals(2, contar(c, "filial"));
            assertEquals(6, contar(c, "carro"));
            assertEquals(1, contar(c, "funcionario"));
            assertEquals(3, contar(c, "tarifa"));
            assertEquals(0, contar(c, "reserva"));
        }
        try (Conexao c = new Conexao(arquivo)) {
            assertEquals(6, contar(c, "carro"));
        }
    }

    @Test
    void connectionStringDoNeonViraUrlJdbc() {
        assertEquals("jdbc:postgresql://ep-x.sa-east-1.aws.neon.tech/neondb?sslmode=require&user=u&password=p",
                Conexao.paraJdbc("postgresql://u:p@ep-x.sa-east-1.aws.neon.tech/neondb?sslmode=require"));
        assertEquals("jdbc:postgresql://host:5433/db?sslmode=require&user=u",
                Conexao.paraJdbc("postgres://u@host:5433/db"));
        assertEquals("jdbc:sqlite:locadora.db", Conexao.paraJdbc("locadora.db"));
        assertEquals("jdbc:postgresql://h/db", Conexao.paraJdbc("jdbc:postgresql://h/db"));
    }

    @Test
    void schemaPostgresTrocaOsTipos() {
        assertEquals("id SERIAL PRIMARY KEY, valor DOUBLE PRECISION NOT NULL",
                BancoDeDados.paraPostgres("id INTEGER PRIMARY KEY AUTOINCREMENT, valor REAL NOT NULL"));
    }

    @Test
    void tarifasPorGrupo() {
        try (Conexao c = new Conexao(pasta.resolve("teste.db").toString())) {
            TarifaDAO tarifas = new TarifaDAO(c);
            assertEquals(120.0, tarifas.valorDiaria(Carro.Grupo.A), 0.001);
            assertEquals(180.0, tarifas.valorDiaria(Carro.Grupo.B), 0.001);
            assertEquals(260.0, tarifas.valorDiaria(Carro.Grupo.C), 0.001);
        }
    }

    @Test
    void chavesEstrangeirasEstaoAtivas() {
        try (Conexao c = new Conexao(pasta.resolve("teste.db").toString())) {
            FilialDAO filiais = new FilialDAO(c);
            BancoException e = assertThrows(BancoException.class, () -> filiais.remover("11.111.111/0001-11"));
            assertEquals(true, e.getMessage().startsWith("Operação não permitida"));
        }
    }
}
