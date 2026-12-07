package dao;

import model.Carro;

public class TarifaDAO extends Dao {
    public TarifaDAO(Conexao conexao) {
        super(conexao);
    }

    public double valorDiaria(Carro.Grupo grupo) {
        Double valor = buscar("SELECT valor_diaria FROM tarifa WHERE grupo = ?", rs -> rs.getDouble(1), grupo);
        if (valor == null) {
            throw new IllegalStateException("Tarifa do grupo " + grupo + " não cadastrada");
        }
        return valor;
    }
}
