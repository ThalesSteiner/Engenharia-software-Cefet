package model;

import java.util.ArrayList;
import java.util.List;

public class Filial {
    public static final int CAPACIDADE_MAXIMA_CARROS = 100;

    private final String cnpj;
    private String endereco;
    private Funcionario gerente;
    private boolean principal;
    private final List<Funcionario> funcionarios = new ArrayList<>();
    private final List<Carro> carros = new ArrayList<>();

    public Filial(String cnpj, String endereco, Funcionario gerente) {
        this.cnpj = cnpj;
        this.endereco = endereco;
        this.gerente = gerente;
    }

    public void cadastrar(List<Filial> rede) {
        if (rede.stream().anyMatch(f -> f.cnpj.equals(cnpj))) {
            throw new IllegalArgumentException("Filial já cadastrada");
        }
        rede.add(this);
        if (rede.size() == 1) principal = true;
    }

    public void definirPrincipal(List<Filial> rede) {
        rede.forEach(f -> f.principal = false);
        principal = true;
    }

    public void adicionarCarros(Carro... novos) {
        if (novos == null) throw new IllegalArgumentException("Lista de carros obrigatória");
        List<Carro> aAdicionar = new ArrayList<>();
        for (Carro carro : novos) {
            if (carro == null) throw new IllegalArgumentException("Carro obrigatório");
            if (!carros.contains(carro) && !aAdicionar.contains(carro)) aAdicionar.add(carro);
        }
        if (carros.size() + aAdicionar.size() > CAPACIDADE_MAXIMA_CARROS) {
            throw new IllegalStateException("Capacidade máxima de carros da filial excedida");
        }
        for (Carro carro : novos) {
            if (carro.getFilial() != null && carro.getFilial() != this) {
                carro.getFilial().removerCarro(carro);
            }
            if (!carros.contains(carro)) carros.add(carro);
            carro.setFilial(this);
        }
    }

    public void removerCarro(Carro carro) {
        carros.remove(carro);
        if (carro.getFilial() == this) carro.setFilial(null);
    }

    public int verificarDisponibilidade(Carro.Grupo grupo) {
        return (int) carros.stream().filter(c -> c.getGrupo() == grupo
                && c.isDisponivel(java.time.LocalDate.now(),
                java.time.LocalDate.now().plusDays(1), 0)).count();
    }

    void adicionarFuncionario(Funcionario funcionario) {
        if (!funcionarios.contains(funcionario)) funcionarios.add(funcionario);
    }

    public List<Carro> getCarros() { return List.copyOf(carros); }
    public List<Funcionario> getFuncionarios() { return List.copyOf(funcionarios); }
    public String getCnpj() { return cnpj; }
    public String getEndereco() { return endereco; }
    public Funcionario getGerente() { return gerente; }
    public boolean isPrincipal() { return principal; }
}
