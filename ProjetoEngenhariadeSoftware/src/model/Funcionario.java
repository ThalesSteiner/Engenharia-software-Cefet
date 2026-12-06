package model;

import java.util.ArrayList;
import java.util.List;

public class Funcionario extends Usuario {
    private String cargo;
    private String endereco;
    private double salario;
    private Filial filial;

    public Funcionario(String cpf, String nome, String numeroCartao, String id,
                       String senha, String email, String cargo, String endereco,
                       double salario) {
        super(cpf, nome, numeroCartao, id, senha, email);
        if (salario < 0) throw new IllegalArgumentException("Salário inválido");
        this.cargo = cargo;
        this.endereco = endereco;
        this.salario = salario;
    }

    public void vincularFilial(Filial filial) {
        this.filial = filial;
        filial.adicionarFuncionario(this);
    }

    public List<Cliente> verTodosCadastros(List<Cliente> clientes) {
        return new ArrayList<>(clientes);
    }

    public String getCargo() { return cargo; }
    public String getEndereco() { return endereco; }
    public double getSalario() { return salario; }
    public Filial getFilial() { return filial; }
}
