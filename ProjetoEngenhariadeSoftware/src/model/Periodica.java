package model;

import java.time.LocalDate;

public class Periodica extends Manutencao {
    private LocalDate proximaRevisao;

    public Periodica(int id, Carro carro, LocalDate inicio, LocalDate previsaoFim,
                     String oficina, double valor) {
        super(id, carro, inicio, previsaoFim, oficina, valor);
    }

    public void agendarProxima() {
        proximaRevisao = dataInicio.plusMonths(3);
    }

    @Override
    public void finalizar() {
        super.finalizar();
        carro.registrarRevisao(LocalDate.now());
        carro.setEstado(Carro.Estado.DISPONIVEL);
    }

    @Override
    public double calcularValorTotal() { return valor; }
    public LocalDate getProximaRevisao() { return proximaRevisao; }
}
