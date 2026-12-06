package model;

import java.time.LocalDate;

public class Corretiva extends Manutencao {
    private final double valorPecas;

    public Corretiva(int id, Carro carro, LocalDate inicio, LocalDate previsaoFim,
                     String oficina, double valor, double valorPecas) {
        super(id, carro, inicio, previsaoFim, oficina, valor);
        if (valorPecas < 0) throw new IllegalArgumentException("Valor das peças inválido");
        this.valorPecas = valorPecas;
    }

    @Override
    public double calcularValorTotal() { return valor + valorPecas; }
    public double getValorPecas() { return valorPecas; }
}
