package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Devolucao {
    private static final double ALIQUOTA_IMPOSTO = 0.02;

    private final Reserva reserva;
    private final Carro carro;
    private final LocalDate data;
    private final int kmRodados;
    private final Filial filialOrigem;
    private final Filial filialDestino;
    private final List<Manutencao> manutencoes = new ArrayList<>();
    private boolean revisada;
    private boolean taxasCalculadas;
    private boolean finalizada;
    private double taxasDevidas;
    private Pagamento pagamentoTaxas;

    public Devolucao(Reserva reserva, LocalDate data, int kmRodados, Filial filialDestino) {
        if (reserva == null || reserva.getStatus() != Reserva.Status.EXECUTANDO
                || reserva.getCarro() == null || data == null
                || data.isBefore(reserva.getDataRetirada())
                || kmRodados < 0 || filialDestino == null) {
            throw new IllegalArgumentException("Dados de devolução inválidos");
        }
        this.reserva = reserva;
        Carro carro = reserva.getCarro();
        this.carro = carro;
        this.data = data;
        this.kmRodados = kmRodados;
        this.filialOrigem = carro.getFilial();
        this.filialDestino = filialDestino;
    }

    public void adicionarManutencao(Manutencao manutencao) {
        if (revisada) throw new IllegalStateException("A revisão já foi concluída");
        if (manutencao == null || manutencao.getCarro() != carro) {
            throw new IllegalArgumentException("Manutenção deve pertencer ao carro devolvido");
        }
        manutencoes.add(manutencao);
    }

    public boolean revisar() {
        if (revisada) throw new IllegalStateException("Devolução já revisada");
        int novaQuilometragem = Math.addExact(carro.getQuilometragem(), kmRodados);
        filialDestino.adicionarCarros(carro);
        carro.atualizarQuilometragem(novaQuilometragem);
        boolean pendente = manutencoes.stream()
                .anyMatch(m -> m.getSituacao() != Manutencao.Situacao.FINALIZADA);
        boolean revisaoVencida = !carro.estaEmDia(data, carro.getQuilometragem());
        carro.registrarDevolucao();
        carro.setEstado(pendente || revisaoVencida
                ? Carro.Estado.EM_MANUTENCAO : Carro.Estado.DISPONIVEL);
        revisada = true;
        return !pendente && !revisaoVencida;
    }

    public double calcularTaxas(double taxaLocal, double taxaOutraFilial) {
        if (!revisada || finalizada || taxasCalculadas) {
            throw new IllegalStateException("Taxas devem ser calculadas após a revisão e uma única vez");
        }
        if (!valorValido(taxaLocal) || !valorValido(taxaOutraFilial)) {
            throw new IllegalArgumentException("Taxa inválida");
        }
        double imposto = Math.round(reserva.calcularValor() * ALIQUOTA_IMPOSTO * 100.0) / 100.0;
        taxasDevidas = imposto + taxaLocal
                + (filialOrigem != null && filialOrigem != filialDestino ? taxaOutraFilial : 0);
        if (!valorValido(taxasDevidas)) throw new IllegalArgumentException("Total de taxas inválido");
        taxasCalculadas = true;
        return taxasDevidas;
    }

    public Pagamento gerarPagamentoTaxas(FormaPagamento forma, String numeroCartao) {
        if (!revisada || !taxasCalculadas || finalizada || pagamentoTaxas != null) {
            throw new IllegalStateException("Taxas devem ser calculadas antes do pagamento");
        }
        if ((forma == FormaPagamento.CARTAO_CREDITO || forma == FormaPagamento.CARTAO_DEBITO)
                && !reserva.getMotorista().possuiCartao(numeroCartao)) {
            throw new IllegalStateException("O cartão precisa pertencer ao motorista");
        }
        pagamentoTaxas = new Pagamento(reserva.getCliente().getCpf(), taxasDevidas, forma);
        return pagamentoTaxas;
    }

    public void finalizar() {
        if (!revisada || !taxasCalculadas || finalizada) {
            throw new IllegalStateException("Devolução deve ser revisada e ter as taxas calculadas");
        }
        if (pagamentoTaxas == null || !pagamentoTaxas.isConfirmado()) {
            throw new IllegalStateException("Pagamento confirmado das taxas é obrigatório");
        }
        reserva.finalizar();
        finalizada = true;
    }

    public boolean isRevisada() { return revisada; }
    public boolean isFinalizada() { return finalizada; }
    public LocalDate getData() { return data; }

    private boolean valorValido(double valor) {
        return !Double.isNaN(valor) && !Double.isInfinite(valor) && valor >= 0;
    }
}
