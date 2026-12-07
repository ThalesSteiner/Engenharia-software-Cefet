package model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class Motorista {
    private final String cpf;
    private final String nome;
    private final String cnh;
    private final LocalDate dataNascimento;
    private final LocalDate dataEmissaoCnh;
    private final LocalDate dataValidadeCnh;
    private final String numeroCartao;

    public Motorista(String cpf, String nome, String cnh) {
        this(cpf, nome, cnh, null, null, null, null);
    }

    public Motorista(String cpf, String nome, String cnh, LocalDate dataNascimento,
                     LocalDate dataEmissaoCnh, String numeroCartao) {
        this(cpf, nome, cnh, dataNascimento, dataEmissaoCnh, null, numeroCartao);
    }

    public Motorista(String cpf, String nome, String cnh, LocalDate dataNascimento,
                     LocalDate dataEmissaoCnh, LocalDate dataValidadeCnh,
                     String numeroCartao) {
        this.cpf = Objects.requireNonNull(cpf, "CPF obrigatório");
        this.nome = Objects.requireNonNull(nome, "Nome obrigatório");
        this.cnh = Objects.requireNonNull(cnh, "CNH obrigatória");
        this.dataNascimento = dataNascimento;
        this.dataEmissaoCnh = dataEmissaoCnh;
        this.dataValidadeCnh = dataValidadeCnh;
        this.numeroCartao = numeroCartao;
    }

    public boolean cadastrar(List<Motorista> motoristas) {
        if (motoristas.stream().anyMatch(m -> m.cnh.equalsIgnoreCase(cnh))) return false;
        motoristas.add(this);
        return true;
    }

    public boolean atendeRequisitos(LocalDate data) {
        if (data == null || dataNascimento == null || dataEmissaoCnh == null
                || dataValidadeCnh == null) return false;
        return dataNascimento.plusYears(25).isBefore(data)
                && !dataEmissaoCnh.plusYears(1).isAfter(data)
                && !dataValidadeCnh.isBefore(data);
    }

    public boolean atendeRequisitos(LocalDate retirada, LocalDate devolucao) {
        return retirada != null && devolucao != null && !devolucao.isBefore(retirada)
                && atendeRequisitos(retirada) && !dataValidadeCnh.isBefore(devolucao);
    }

    public boolean possuiCartao(String numero) {
        return numeroCartao != null && numeroCartao.equals(numero);
    }

    public String getCpf() { return cpf; }
    public String getNome() { return nome; }
    public String getCnh() { return cnh; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public LocalDate getDataEmissaoCnh() { return dataEmissaoCnh; }
    public LocalDate getDataValidadeCnh() { return dataValidadeCnh; }
    public String getNumeroCartao() { return numeroCartao; }
}
