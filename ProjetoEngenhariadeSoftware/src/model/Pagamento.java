package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

public class Pagamento {
    public enum Situacao { PENDENTE, CONFIRMADO, RECUSADO }

    private final String cpf;
    private final double valor;
    private final FormaPagamento forma;
    private final LocalDateTime criadoEm;
    private Situacao situacao = Situacao.PENDENTE;

    public Pagamento(String cpf, double valor, FormaPagamento forma) {
        this(cpf, valor, forma, LocalDateTime.now());
    }

    Pagamento(String cpf, double valor, FormaPagamento forma, LocalDateTime criadoEm) {
        if (valor < 0 || forma == null) throw new IllegalArgumentException("Pagamento inválido");
        this.cpf = cpf;
        this.valor = valor;
        this.forma = forma;
        this.criadoEm = Objects.requireNonNull(criadoEm, "Data de criação obrigatória");
    }

    public void confirmar() {
        if (situacao != Situacao.PENDENTE) throw new IllegalStateException("Pagamento não está pendente");
        if (isExpirado()) {
            situacao = Situacao.RECUSADO;
            throw new IllegalStateException("Prazo de pagamento expirado");
        }
        situacao = Situacao.CONFIRMADO;
    }

    public NFS emitirNFS(String cnpj, String banco) {
        if (situacao != Situacao.CONFIRMADO) throw new IllegalStateException("Pagamento não confirmado");
        return new NFS(cpf, cnpj, valor, banco, forma, LocalDate.now());
    }

    public boolean isExpirado() { return !LocalDateTime.now().isBefore(criadoEm.plusMinutes(10)); }
    public boolean isConfirmado() { return situacao == Situacao.CONFIRMADO; }
    public String getCpf() { return cpf; }
    public double getValor() { return valor; }
    public FormaPagamento getForma() { return forma; }
    public Situacao getSituacao() { return situacao; }
}
