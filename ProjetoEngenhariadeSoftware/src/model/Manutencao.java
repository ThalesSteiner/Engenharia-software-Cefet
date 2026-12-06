package model;

import java.time.LocalDate;
import java.util.Objects;

public abstract class Manutencao {
    public enum Situacao { ABERTA, EM_ANDAMENTO, FINALIZADA }

    protected final int id;
    protected final Carro carro;
    protected final LocalDate dataInicio;
    protected LocalDate previsaoFim;
    protected String oficina;
    protected double valor;
    protected Situacao situacao = Situacao.ABERTA;

    protected Manutencao(int id, Carro carro, LocalDate dataInicio,
                         LocalDate previsaoFim, String oficina, double valor) {
        if (valor < 0) throw new IllegalArgumentException("Valor de manutenção inválido");
        this.id = id;
        this.carro = Objects.requireNonNull(carro, "Carro obrigatório");
        this.dataInicio = Objects.requireNonNull(dataInicio, "Data inicial obrigatória");
        if (previsaoFim != null && previsaoFim.isBefore(dataInicio)) {
            throw new IllegalArgumentException("Previsão de fim anterior ao início");
        }
        this.previsaoFim = previsaoFim;
        this.oficina = oficina;
        this.valor = valor;
    }

    public void iniciar() {
        if (situacao != Situacao.ABERTA) throw new IllegalStateException("Manutenção não está aberta");
        situacao = Situacao.EM_ANDAMENTO;
        carro.setEstado(Carro.Estado.EM_MANUTENCAO);
    }

    public void finalizar() {
        if (situacao != Situacao.EM_ANDAMENTO) throw new IllegalStateException("Manutenção não está em andamento");
        situacao = Situacao.FINALIZADA;
        carro.setEstado(carro.estaEmDia(LocalDate.now(), carro.getQuilometragem())
                ? Carro.Estado.DISPONIVEL : Carro.Estado.EM_MANUTENCAO);
    }

    public abstract double calcularValorTotal();
    public Situacao getSituacao() { return situacao; }
    public Carro getCarro() { return carro; }
}
