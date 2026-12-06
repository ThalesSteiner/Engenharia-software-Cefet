package model;

public class Contrato {
    private final String nome;
    private final String cpf;
    private final String cnpj;
    private final int periodoEmDias;
    private final Carro carro;
    private final double valor;
    private final FormaPagamento formaPagamento;
    private boolean ativo = true;

    public Contrato(String nome, String cpf, String cnpj, int periodoEmDias,
                    Carro carro, double valor, FormaPagamento formaPagamento) {
        this.nome = nome;
        this.cpf = cpf;
        this.cnpj = cnpj;
        this.periodoEmDias = periodoEmDias;
        this.carro = carro;
        this.valor = valor;
        this.formaPagamento = formaPagamento;
    }

    public void cancelar() { ativo = false; }
    public String getNome() { return nome; }
    public String getCpf() { return cpf; }
    public String getCnpj() { return cnpj; }
    public int getPeriodoEmDias() { return periodoEmDias; }
    public Carro getCarro() { return carro; }
    public double getValor() { return valor; }
    public FormaPagamento getFormaPagamento() { return formaPagamento; }
    public boolean isAtivo() { return ativo; }
}
