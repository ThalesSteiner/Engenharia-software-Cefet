package dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

abstract class Dao {
    interface Leitor<T> {
        T ler(ResultSet rs) throws SQLException;
    }

    protected final Conexao conexao;

    protected Dao(Conexao conexao) {
        this.conexao = conexao;
    }

    protected int executar(String sql, Object... parametros) {
        try (PreparedStatement ps = conexao.get().prepareStatement(sql)) {
            preencher(ps, parametros);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new BancoException(traduzir(e), e);
        }
    }

    protected int inserir(String sql, Object... parametros) {
        try (PreparedStatement ps = conexao.get().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(ps, parametros);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new BancoException(traduzir(e), e);
        }
    }

    protected <T> List<T> listar(String sql, Leitor<T> leitor, Object... parametros) {
        try (PreparedStatement ps = conexao.get().prepareStatement(sql)) {
            preencher(ps, parametros);
            List<T> resultado = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(leitor.ler(rs));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new BancoException(traduzir(e), e);
        }
    }

    protected <T> T buscar(String sql, Leitor<T> leitor, Object... parametros) {
        List<T> lista = listar(sql, leitor, parametros);
        return lista.isEmpty() ? null : lista.get(0);
    }

    private static void preencher(PreparedStatement ps, Object... parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            Object p = parametros[i];
            if (p instanceof LocalDate data) {
                ps.setString(i + 1, data.toString());
            } else if (p instanceof Enum<?> e) {
                ps.setString(i + 1, e.name());
            } else if (p instanceof Boolean b) {
                ps.setInt(i + 1, b ? 1 : 0);
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    protected static LocalDate data(ResultSet rs, String coluna) throws SQLException {
        String valor = rs.getString(coluna);
        return valor == null || valor.isBlank() ? null : LocalDate.parse(valor);
    }

    private static String traduzir(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage();
        String m = msg.toLowerCase();
        if (m.contains("foreign key")) {
            return "Operação não permitida: o registro está ligado a outros dados (reservas, carros ou contratos)";
        }
        if (m.contains("unique") || m.contains("primary key") || m.contains("duplicate key")) {
            String detalhe = msg.contains("constraint failed: ")
                    ? msg.replaceAll("(?s).*constraint failed: ", "").replace(")", "")
                    : msg.replaceAll("(?s).*Detail: ", "").replaceAll("(?s)\n.*", "").trim();
            return "Já existe um registro com esses dados (" + detalhe + ")";
        }
        return "Erro no banco de dados: " + msg;
    }
}
