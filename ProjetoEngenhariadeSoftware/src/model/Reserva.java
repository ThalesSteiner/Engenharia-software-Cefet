package model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Reserva {
    public enum Status { ABERTA, EXECUTANDO, FINALIZADA, CANCELADA }

    private final Cliente cliente;
    private final Carro.Grupo grupo;
    private final LocalDate dataRetirada;
    private LocalDate dataDevolucao;
    private final Motorista motorista;
    private final int kmPretendidos;
    private final double valorDiariaSolicitado;
    private Carro carro;
    private Status status = Status.ABERTA;
    private Contrato contrato;
    private boolean aluguelGratuito;
    private int pontosNecessarios;
    private LocalDate dataSolicitacaoBeneficio;
    private double custosExtras;
    private final List<Pagamento> pagamentos = new ArrayList<>();

    public Reserva(Cliente cliente, Carro.Grupo grupo, LocalDate dataRetirada,
                   LocalDate dataDevolucao, Motorista motorista, int kmPretendidos,
                   double valorDiariaSolicitado) {
        if (dataRetirada == null || dataDevolucao == null || !dataDevolucao.isAfter(dataRetirada)
                || kmPretendidos < 0 || !valorValido(valorDiariaSolicitado)
                || valorDiariaSolicitado == 0) {
            throw new IllegalArgumentException("Dados da reserva inválidos");
        }
        this.cliente = Objects.requireNonNull(cliente, "Cliente obrigatório");
        this.grupo = grupo == null ? Carro.Grupo.A : grupo;
        this.dataRetirada = dataRetirada;
        this.dataDevolucao = dataDevolucao;
        this.motorista = Objects.requireNonNull(motorista, "Motorista obrigatório");
        this.kmPretendidos = kmPretendidos;
        this.valorDiariaSolicitado = valorDiariaSolicitado;
    }

    public void escolherCarro(Carro carro) {
        verificarPrazoPagamento();
        if (status != Status.ABERTA) throw new IllegalStateException("Reserva não está aberta");
        if (contrato != null) throw new IllegalStateException("Carro não pode ser alterado após gerar o contrato");
        if (carro == null || carro.getGrupo().ordinal() < grupo.ordinal()) {
            throw new IllegalArgumentException("Carro incompatível com o grupo reservado");
        }
        if (!carro.isDisponivel(dataRetirada, dataDevolucao, kmPretendidos, this)) {
            throw new IllegalStateException("Carro indisponível ou com revisão vencida");
        }
        if (this.carro != null && this.carro != carro) this.carro.liberarReserva(this);
        this.carro = carro;
        carro.registrarReserva(this);
    }

    public Pagamento gerarPagamento(FormaPagamento forma) {
        return gerarPagamento(forma, cliente.getNumeroCartao());
    }

    public Pagamento gerarPagamento(FormaPagamento forma, String numeroCartao) {
        verificarPrazoPagamento();
        if (status != Status.ABERTA) throw new IllegalStateException("Reserva não está aberta");
        if (carro == null) throw new IllegalStateException("Escolha um carro antes do pagamento");
        if (contrato == null || !contrato.isAtivo()) {
            throw new IllegalStateException("Gere um contrato antes do pagamento");
        }
        if (contrato.getFormaPagamento() != forma) {
            throw new IllegalArgumentException("A forma de pagamento deve corresponder ao contrato");
        }
        if (pagamentos.stream().anyMatch(Pagamento::isConfirmado)) {
            throw new IllegalStateException("Pagamento da reserva já foi confirmado");
        }
        if (aluguelGratuito && !pagamentos.isEmpty()) {
            throw new IllegalStateException("O benefício deve ser aplicado antes do pagamento");
        }
        if ((forma == FormaPagamento.CARTAO_CREDITO || forma == FormaPagamento.CARTAO_DEBITO)
                && !motorista.possuiCartao(numeroCartao)) {
            throw new IllegalStateException("O cartão precisa pertencer ao motorista");
        }
        Pagamento pagamento = new Pagamento(cliente.getCpf(), calcularValor(), forma);
        pagamentos.add(pagamento);
        return pagamento;
    }

    public void executar() {
        verificarPrazoPagamento();
        if (status != Status.ABERTA || carro == null
                || pagamentos.stream().noneMatch(Pagamento::isConfirmado)) {
            throw new IllegalStateException("Reserva exige carro e pagamento confirmado");
        }
        if (!carro.estaPreparadoParaEntrega()) {
            throw new IllegalStateException("O carro precisa estar limpo e abastecido");
        }
        if (aluguelGratuito && !cliente.resgatarPontos(
                pontosNecessarios, dataSolicitacaoBeneficio, dataRetirada)) {
            throw new IllegalStateException("Pontos ou benefício de fidelidade indisponíveis");
        }
        carro.setEstado(Carro.Estado.ALUGADO);
        status = Status.EXECUTANDO;
    }

    public boolean aplicarBeneficioFidelidade(int pontos, LocalDate dataSolicitacao) {
        if (status != Status.ABERTA || contrato != null || aluguelGratuito || !pagamentos.isEmpty()
                || !cliente.podeResgatarPontos(pontos, dataSolicitacao, dataRetirada)) {
            return false;
        }
        aluguelGratuito = true;
        pontosNecessarios = pontos;
        dataSolicitacaoBeneficio = dataSolicitacao;
        return true;
    }

    public Contrato gerarContrato(FormaPagamento forma) {
        verificarPrazoPagamento();
        if (status != Status.ABERTA) throw new IllegalStateException("Reserva não está aberta");
        if (contrato != null) throw new IllegalStateException("Contrato já foi gerado");
        if (carro == null) throw new IllegalStateException("Escolha um carro antes do contrato");
        Objects.requireNonNull(forma, "Forma de pagamento obrigatória");
        contrato = new Contrato(cliente.getNome(), cliente.getCpf(),
                carro.getFilial() == null ? "" : carro.getFilial().getCnpj(),
                (int) dias(), carro, calcularValor(), forma);
        return contrato;
    }

    public void adicionarCustoExtra(double valor) {
        verificarPrazoPagamento();
        if (status != Status.ABERTA || contrato != null || !pagamentos.isEmpty()) {
            throw new IllegalStateException("Custos extras devem ser informados antes do contrato e do pagamento");
        }
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < 0
                || Double.isInfinite(custosExtras + valor)) {
            throw new IllegalArgumentException("Custo extra inválido");
        }
        custosExtras += valor;
    }

    public void finalizar() {
        if (status != Status.EXECUTANDO) throw new IllegalStateException("Reserva não está em execução");
        status = Status.FINALIZADA;
        if (carro != null) carro.liberarReserva(this);
        cliente.registrarLocacao(LocalDate.now());
    }

    public void cancelar() {
        if (status == Status.EXECUTANDO || status == Status.FINALIZADA) {
            throw new IllegalStateException("Reserva não pode ser cancelada");
        }
        status = Status.CANCELADA;
        if (carro != null) carro.liberarReserva(this);
        if (contrato != null) contrato.cancelar();
    }

    public boolean verificarPrazoPagamento() {
        boolean expirado = pagamentos.stream().anyMatch(Pagamento::isExpirado)
                && pagamentos.stream().noneMatch(Pagamento::isConfirmado);
        if (expirado && status == Status.ABERTA) cancelar();
        return expirado;
    }

    public double calcularValor() {
        double valorBase = aluguelGratuito ? 0 : valorDiariaSolicitado * dias();
        return valorBase + custosExtras;
    }

    private static boolean valorValido(double valor) {
        return !Double.isNaN(valor) && !Double.isInfinite(valor) && valor >= 0;
    }

    private long dias() { return Math.max(1, ChronoUnit.DAYS.between(dataRetirada, dataDevolucao)); }
    public boolean isAtiva() {
        verificarPrazoPagamento();
        return status == Status.ABERTA || status == Status.EXECUTANDO;
    }
    public Cliente getCliente() { return cliente; }
    public Carro getCarro() { return carro; }
    public Motorista getMotorista() { return motorista; }
    public Contrato getContrato() { return contrato; }
    public Status getStatus() { verificarPrazoPagamento(); return status; }
    public LocalDate getDataRetirada() { return dataRetirada; }
    public LocalDate getDataDevolucao() { return dataDevolucao; }
    public List<Pagamento> getPagamentos() { return List.copyOf(pagamentos); }
}
