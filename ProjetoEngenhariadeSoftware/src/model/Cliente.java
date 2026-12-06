package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class Cliente extends Usuario {
    private final Motorista motorista;
    private boolean bloqueado;
    private final List<String> queixas = new ArrayList<>();
    private final List<Reserva> reservas = new ArrayList<>();
    private final List<LocalDate> locacoesConcluidas = new ArrayList<>();
    private final List<CreditoPontos> creditos = new ArrayList<>();

    private static class CreditoPontos {
        private int quantidade;
        private final LocalDate validade;

        private CreditoPontos(int quantidade, LocalDate validade) {
            this.quantidade = quantidade;
            this.validade = validade;
        }
    }

    public Cliente(String cpf, String nome, String numeroCartao, String id,
                   String senha, String email, Motorista motorista) {
        super(cpf, nome, numeroCartao, id, senha, email);
        this.motorista = Objects.requireNonNull(motorista, "Motorista obrigatório");
    }

    public Reserva criarReserva(Carro.Grupo grupo, LocalDate retirada, LocalDate devolucao,
                                String cnhCondutor, int quilometragemPretendida,
                                boolean seguroCompativel, double valorDiariaSolicitado) {
        if (retirada == null || devolucao == null || !devolucao.isAfter(retirada)
                || retirada.isBefore(LocalDate.now()) || quilometragemPretendida < 0) {
            throw new IllegalArgumentException("Período ou quilometragem da reserva inválidos");
        }
        if (bloqueado) throw new IllegalStateException("Cliente bloqueado");
        if (!motorista.getCnh().equalsIgnoreCase(cnhCondutor)) {
            throw new IllegalArgumentException("CNH não pertence ao motorista cadastrado");
        }
        if (!seguroCompativel) {
            throw new IllegalStateException("Seguro incompatível com as regras do país visitado");
        }
        if (!motorista.atendeRequisitos(retirada, devolucao)) {
            throw new IllegalStateException("Motorista não atende aos requisitos de idade e CNH");
        }
        for (Reserva reserva : reservas) {
            if (reserva.isAtiva() && retirada.isBefore(reserva.getDataDevolucao())
                    && reserva.getDataRetirada().isBefore(devolucao)) {
                throw new IllegalStateException("Já existe uma reserva no período informado");
            }
        }
        Reserva reserva = new Reserva(this, grupo, retirada, devolucao,
                motorista, quilometragemPretendida, valorDiariaSolicitado);
        reservas.add(reserva);
        return reserva;
    }

    public void realizarQueixa(String texto) {
        if (texto == null || texto.trim().isEmpty()) throw new IllegalArgumentException("Queixa vazia");
        queixas.add(texto);
    }

    public void bloquear() { bloqueado = true; }
    public void desbloquear() { bloqueado = false; }

    public void adicionarPontos(int quantidade, LocalDate dataCredito) {
        if (quantidade <= 0 || dataCredito == null) throw new IllegalArgumentException("Crédito inválido");
        creditos.add(new CreditoPontos(quantidade, dataCredito.plusYears(3)));
    }

    public int getPontosValidos(LocalDate data) {
        if (data == null) throw new IllegalArgumentException("Data inválida");
        return creditos.stream().filter(c -> c.validade.isAfter(data))
                .mapToInt(c -> c.quantidade).sum();
    }

    public boolean temBeneficioFidelidade(LocalDate data) {
        if (data == null) return false;
        return locacoesConcluidas.stream().filter(d -> d.getYear() == data.getYear()).count() >= 4;
    }

    public boolean podeResgatarPontos(int quantidade, LocalDate solicitacao, LocalDate retirada) {
        return quantidade > 0 && solicitacao != null && retirada != null
                && !retirada.isBefore(solicitacao.plusDays(14))
                && temBeneficioFidelidade(solicitacao)
                && getPontosValidos(solicitacao) >= quantidade;
    }

    public boolean resgatarPontos(int quantidade, LocalDate solicitacao, LocalDate retirada) {
        if (!podeResgatarPontos(quantidade, solicitacao, retirada)) return false;
        int restantes = quantidade;
        creditos.sort(Comparator.comparing(c -> c.validade));
        for (CreditoPontos credito : creditos) {
            if (!credito.validade.isAfter(solicitacao)) continue;
            int utilizados = Math.min(credito.quantidade, restantes);
            credito.quantidade -= utilizados;
            restantes -= utilizados;
            if (restantes == 0) break;
        }
        creditos.removeIf(c -> c.quantidade == 0);
        return true;
    }

    void registrarLocacao(LocalDate data) { locacoesConcluidas.add(data); }

    public Motorista getMotorista() { return motorista; }
    public boolean isBloqueado() { return bloqueado; }
    public List<String> getQueixas() { return List.copyOf(queixas); }
    public List<Reserva> getReservas() { return List.copyOf(reservas); }
}
