package model;

import java.util.Objects;

public class Usuario {
    private final String cpf;
    private String nome;
    private String numeroCartao;
    private final String id;
    private String senha;
    private String email;

    public Usuario(String cpf, String nome, String numeroCartao, String id,
                   String senha, String email) {
        this.cpf = Objects.requireNonNull(cpf, "CPF obrigatório");
        this.nome = Objects.requireNonNull(nome, "Nome obrigatório");
        this.numeroCartao = numeroCartao;
        this.id = Objects.requireNonNull(id, "ID obrigatório");
        this.senha = Objects.requireNonNull(senha, "Senha obrigatória");
        this.email = Objects.requireNonNull(email, "E-mail obrigatório");
    }

    public boolean logar(String cpf, String senha) {
        return this.cpf.equalsIgnoreCase(cpf) && this.senha.equals(senha);
    }

    public boolean alterarDados(String senhaAtual, String nome, String numeroCartao,
                                String novaSenha, String email) {
        if (senhaAtual == null || !senha.equals(senhaAtual)) return false;
        if (nome != null && !nome.trim().isEmpty()) this.nome = nome;
        if (numeroCartao != null) this.numeroCartao = numeroCartao;
        if (novaSenha != null && !novaSenha.isEmpty()) this.senha = novaSenha;
        if (email != null && !email.trim().isEmpty()) this.email = email;
        return true;
    }

    public String getCpf() { return cpf; }
    public String getNome() { return nome; }
    public String getNumeroCartao() { return numeroCartao; }
    public String getId() { return id; }
    public String getEmail() { return email; }
}
