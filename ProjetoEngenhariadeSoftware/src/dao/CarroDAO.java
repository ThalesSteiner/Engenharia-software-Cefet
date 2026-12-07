package dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import model.Carro;
import model.Filial;

public class CarroDAO extends Dao {
    public record Linha(String chassi, String placa, String cor, String modelo, int ano, String marca,
                        Carro.Grupo grupo, Carro.Estado estado, String filialCnpj, int quilometragem,
                        int kmUltimaRevisao, java.time.LocalDate dataUltimaRevisao) {
        public Carro paraModel(Map<String, Filial> filiais) {
            Carro carro = new Carro(chassi, placa, cor, modelo, ano, marca, grupo,
                    quilometragem, kmUltimaRevisao, dataUltimaRevisao);
            Filial filial = filialCnpj == null ? null : filiais.get(filialCnpj);
            if (filial != null) {
                filial.adicionarCarros(carro);
            }
            if (estado == Carro.Estado.ALUGADO) {
                carro.atualizarPreparacao(true, true);
            }
            carro.setEstado(estado);
            return carro;
        }
    }

    public CarroDAO(Conexao conexao) {
        super(conexao);
    }

    public void inserir(Carro carro, int kmUltimaRevisao, java.time.LocalDate dataUltimaRevisao) {
        executar("INSERT INTO carro (chassi, placa, cor, modelo, ano, marca, grupo, estado, filial_cnpj,"
                        + " quilometragem, km_ultima_revisao, data_ultima_revisao) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                carro.getChassi(), carro.getPlaca(), carro.getCor(), carro.getModelo(), carro.getAno(),
                carro.getMarca(), carro.getGrupo(), carro.getEstado(), cnpj(carro),
                carro.getQuilometragem(), kmUltimaRevisao, dataUltimaRevisao);
    }

    public void atualizar(String chassiOriginal, Carro carro) {
        int linhas = executar("UPDATE carro SET chassi = ?, placa = ?, cor = ?, modelo = ?, ano = ?, marca = ?,"
                        + " grupo = ?, estado = ?, filial_cnpj = ?, quilometragem = ? WHERE chassi = ?",
                carro.getChassi(), carro.getPlaca(), carro.getCor(), carro.getModelo(), carro.getAno(),
                carro.getMarca(), carro.getGrupo(), carro.getEstado(), cnpj(carro),
                carro.getQuilometragem(), chassiOriginal);
        if (linhas == 0) {
            throw new IllegalArgumentException("Carro " + chassiOriginal + " não encontrado");
        }
    }

    public void atualizarSituacao(Carro carro) {
        executar("UPDATE carro SET estado = ?, filial_cnpj = ?, quilometragem = ? WHERE chassi = ?",
                carro.getEstado(), cnpj(carro), carro.getQuilometragem(), carro.getChassi());
    }

    public void remover(String chassi) {
        if (executar("DELETE FROM carro WHERE chassi = ?", chassi) == 0) {
            throw new IllegalArgumentException("Carro " + chassi + " não encontrado");
        }
    }

    public List<Linha> listar() {
        return listar("SELECT * FROM carro ORDER BY grupo, modelo", CarroDAO::ler);
    }

    public Linha buscar(String chassi) {
        return buscar("SELECT * FROM carro WHERE chassi = ?", CarroDAO::ler, chassi);
    }

    private static Linha ler(ResultSet rs) throws SQLException {
        return new Linha(rs.getString("chassi"), rs.getString("placa"), rs.getString("cor"),
                rs.getString("modelo"), rs.getInt("ano"), rs.getString("marca"),
                Carro.Grupo.valueOf(rs.getString("grupo")), Carro.Estado.valueOf(rs.getString("estado")),
                rs.getString("filial_cnpj"), rs.getInt("quilometragem"), rs.getInt("km_ultima_revisao"),
                data(rs, "data_ultima_revisao"));
    }

    private static String cnpj(Carro carro) {
        return carro.getFilial() == null ? null : carro.getFilial().getCnpj();
    }
}
