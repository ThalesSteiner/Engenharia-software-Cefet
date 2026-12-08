package controller;

import static controller.Entrada.data;
import static controller.Entrada.obrigatorio;
import static controller.Entrada.primeiro;
import static controller.Entrada.texto;

import dao.ClienteDAO;
import dao.Conexao;
import dao.FilialDAO;
import dao.FuncionarioDAO;
import java.time.LocalDate;
import java.util.List;
import model.Cliente;
import model.Funcionario;
import model.Motorista;

public class UsuarioController {
    public enum TipoUsuario { CLIENTE, FUNCIONARIO }

    private final ClienteDAO clienteDAO;
    private final FuncionarioDAO funcionarioDAO;
    private final FilialDAO filialDAO;

    private Cliente clienteLogado;
    private Funcionario funcionarioLogado;

    public UsuarioController(Conexao conexao) {
        this.clienteDAO = new ClienteDAO(conexao);
        this.funcionarioDAO = new FuncionarioDAO(conexao);
        this.filialDAO = new FilialDAO(conexao);
    }

    public boolean usuarioCadastrado(String login) {
        String l = texto(login);
        return l != null && (clienteDAO.buscarPorLogin(l) != null || funcionarioDAO.buscarPorLogin(l) != null);
    }

    public TipoUsuario login(String login, String senha) {
        logoff();
        String l = obrigatorio(login, "Usuário");
        String s = senha == null ? "" : senha;

        Funcionario funcionario = funcionarioDAO.buscarPorLogin(l);
        if (funcionario != null && funcionario.logar(funcionario.getCpf(), s)) {
            funcionarioLogado = funcionario;
            return TipoUsuario.FUNCIONARIO;
        }
        Cliente cliente = clienteDAO.buscarPorLogin(l);
        if (cliente != null && cliente.logar(cliente.getCpf(), s)) {
            clienteLogado = cliente;
            return TipoUsuario.CLIENTE;
        }
        throw new IllegalArgumentException("Usuário ou senha inválidos.");
    }

    public void logoff() {
        clienteLogado = null;
        funcionarioLogado = null;
    }

    public Cliente getClienteLogado() {
        return clienteLogado;
    }

    public Funcionario getFuncionarioLogado() {
        return funcionarioLogado;
    }

    public Cliente cadastrarCliente(DadosCliente dados) {
        String senha = obrigatorio(dados.senha, "Senha");
        Cliente cliente = montarCliente(dados, null, senha);
        if (clienteDAO.buscarPorCpf(cliente.getCpf()) != null || funcionarioDAO.buscarPorCpf(cliente.getCpf()) != null) {
            throw new IllegalArgumentException("Já existe um cliente com o CPF " + cliente.getCpf() + ".");
        }
        if (funcionarioDAO.buscarPorLogin(cliente.getId()) != null || clienteDAO.buscarPorLogin(cliente.getId()) != null) {
            throw new IllegalArgumentException("O ID \"" + cliente.getId() + "\" já está em uso.");
        }
        clienteDAO.inserir(cliente, senha);
        logoff();
        clienteLogado = cliente;
        return cliente;
    }

    public Cliente adicionarCliente(DadosCliente dados) {
        Funcionario f = funcionarioLogado;
        Cliente c = clienteLogado;
        try {
            return cadastrarCliente(dados);
        } finally {
            funcionarioLogado = f;
            clienteLogado = c;
        }
    }

    public Cliente editarCliente(String cpf, DadosCliente dados) {
        Cliente atual = buscarCliente(cpf);
        String novaSenha = texto(dados.senha);
        Cliente editado = montarCliente(dados, atual, novaSenha);
        if (atual.isBloqueado()) {
            editado.bloquear();
        }
        clienteDAO.atualizar(editado, novaSenha);
        if (clienteLogado != null && clienteLogado.getCpf().equals(editado.getCpf())) {
            clienteLogado = clienteDAO.buscarPorCpf(editado.getCpf());
        }
        return editado;
    }

    public Cliente editarMeuPerfil(DadosCliente dados) {
        if (clienteLogado == null) {
            throw new IllegalStateException("Nenhum cliente logado.");
        }
        return editarCliente(clienteLogado.getCpf(), dados);
    }

    public void editarPerfilFuncionario(String nome, String numeroCartao, String email, String novaSenha) {
        Funcionario f = funcionarioLogado;
        if (f == null) {
            throw new IllegalStateException("Nenhum funcionário logado.");
        }
        String e = primeiro(email, f.getEmail());
        validarEmail(e);
        funcionarioDAO.atualizarPerfil(f.getCpf(), primeiro(nome, f.getNome()),
                primeiro(numeroCartao, f.getNumeroCartao()), e, texto(novaSenha));
        funcionarioLogado = funcionarioDAO.buscarPorLogin(f.getCpf());
    }

    public void removerCliente(String cpf) {
        buscarCliente(cpf);
        clienteDAO.remover(cpf.trim());
    }

    public List<Cliente> listarClientes() {
        return clienteDAO.listar();
    }

    public Cliente buscarCliente(String cpf) {
        Cliente c = clienteDAO.buscarPorCpf(obrigatorio(cpf, "CPF"));
        if (c == null) {
            throw new IllegalArgumentException("Cliente com CPF " + cpf.trim() + " não encontrado.");
        }
        return c;
    }

    public List<FuncionarioDAO.Registro> listarFuncionarios() {
        return funcionarioDAO.listar();
    }

    public FuncionarioDAO.Registro buscarFuncionario(String cpf) {
        FuncionarioDAO.Registro f = funcionarioDAO.buscarPorCpf(obrigatorio(cpf, "CPF"));
        if (f == null) {
            throw new IllegalArgumentException("Funcionário com CPF " + cpf.trim() + " não encontrado.");
        }
        return f;
    }

    public Funcionario adicionarFuncionario(DadosFuncionario dados) {
        String cpf = Entrada.digitos(dados.cpf, "CPF", 11);
        if (funcionarioDAO.buscarPorCpf(cpf) != null || clienteDAO.buscarPorCpf(cpf) != null) {
            throw new IllegalArgumentException("O CPF " + cpf + " já está cadastrado.");
        }
        String senha = obrigatorio(dados.senha, "Senha");
        Funcionario f = montarFuncionario(dados, null, cpf, senha);
        verificarLoginLivre(f.getId(), null);
        String filial = filialValida(dados.filialCnpj);
        funcionarioDAO.inserir(f, senha, filial);
        return f;
    }

    public Funcionario editarFuncionario(String cpf, DadosFuncionario dados) {
        FuncionarioDAO.Registro atual = buscarFuncionario(cpf);
        if (texto(dados.cpf) != null && !texto(dados.cpf).equals(atual.cpf())) {
            throw new IllegalArgumentException("O CPF do funcionário não pode ser alterado.");
        }
        String novaSenha = texto(dados.senha);
        Funcionario f = montarFuncionario(dados, atual, atual.cpf(), novaSenha == null ? "" : novaSenha);
        verificarLoginLivre(f.getId(), atual.cpf());
        String filial = Entrada.vazio(dados.filialCnpj) ? atual.filialCnpj() : filialValida(dados.filialCnpj);
        funcionarioDAO.atualizar(f, novaSenha, filial);
        if (funcionarioLogado != null && funcionarioLogado.getCpf().equals(atual.cpf())) {
            funcionarioLogado = funcionarioDAO.buscarPorLogin(atual.cpf());
        }
        return f;
    }

    public void removerFuncionario(String cpf) {
        FuncionarioDAO.Registro f = buscarFuncionario(cpf);
        if (funcionarioLogado != null && funcionarioLogado.getCpf().equals(f.cpf())) {
            throw new IllegalArgumentException("Você não pode remover o seu próprio cadastro.");
        }
        funcionarioDAO.remover(f.cpf());
    }

    private Funcionario montarFuncionario(DadosFuncionario d, FuncionarioDAO.Registro atual, String cpf,
                                          String senha) {
        String nome = obrigatorio(primeiro(d.nome, atual == null ? null : atual.nome()), "Nome");
        String cartao = primeiro(d.numeroCartao, atual == null ? null : atual.numeroCartao());
        String id = obrigatorio(primeiro(d.id, atual == null ? null : atual.id()), "ID");
        String email = obrigatorio(primeiro(d.email, atual == null ? null : atual.email()), "E-mail");
        validarEmail(email);
        String cargo = obrigatorio(primeiro(d.cargo, atual == null ? null : atual.cargo()), "Cargo");
        String endereco = primeiro(d.endereco, atual == null ? null : atual.endereco());
        double salario = Entrada.vazio(d.salario)
                ? (atual == null ? 0 : atual.salario())
                : Entrada.decimal(d.salario, "Salário");
        if (salario < 0) {
            throw new IllegalArgumentException("O salário não pode ser negativo.");
        }
        return new Funcionario(cpf, nome, cartao, id, senha, email, cargo, endereco, salario);
    }

    private void verificarLoginLivre(String id, String cpfAtual) {
        Funcionario outroFuncionario = funcionarioDAO.buscarPorLogin(id);
        Cliente outroCliente = clienteDAO.buscarPorLogin(id);
        if ((outroFuncionario != null && !outroFuncionario.getCpf().equals(cpfAtual)) || outroCliente != null) {
            throw new IllegalArgumentException("O ID \"" + id + "\" já está em uso.");
        }
    }

    private String filialValida(String cnpj) {
        String c = texto(cnpj);
        if (c == null) {
            return null;
        }
        if (filialDAO.listar().stream().noneMatch(f -> f.getCnpj().equals(c))) {
            throw new IllegalArgumentException("Filial " + c + " não encontrada.");
        }
        return c;
    }

    private Cliente montarCliente(DadosCliente d, Cliente atual, String senha) {
        Motorista base = atual == null ? null : atual.getMotorista();

        String cpf = atual == null ? Entrada.digitos(d.cpf, "CPF", 11) : atual.getCpf();
        if (atual != null && texto(d.cpf) != null && !texto(d.cpf).equals(cpf)) {
            throw new IllegalArgumentException("O CPF do cliente não pode ser alterado.");
        }
        String nome = obrigatorio(primeiro(d.nome, atual == null ? null : atual.getNome()), "Nome");
        String cartao = primeiro(d.numeroCartao, atual == null ? null : atual.getNumeroCartao());
        String id = obrigatorio(primeiro(d.id, atual == null ? null : atual.getId()), "ID");
        String email = obrigatorio(primeiro(d.email, atual == null ? null : atual.getEmail()), "E-mail");
        validarEmail(email);

        String mCpf = primeiro(d.motoristaCpf, base == null ? null : base.getCpf(), cpf);
        boolean clienteEhMotorista = mCpf.equals(cpf);
        boolean mesmoMotorista = base != null && base.getCpf().equals(mCpf);
        if (!Entrada.vazio(d.motoristaCpf)
                && (atual == null || base == null || !d.motoristaCpf.equals(base.getCpf()))) {
            Entrada.digitos(d.motoristaCpf, "CPF do motorista", 11);
        }
        String mNome = clienteEhMotorista
                ? primeiro(d.motoristaNome, nome)
                : primeiro(d.motoristaNome, mesmoMotorista ? base.getNome() : null);
        String mCartao = clienteEhMotorista
                ? primeiro(d.motoristaCartao, cartao)
                : primeiro(d.motoristaCartao, mesmoMotorista ? base.getNumeroCartao() : null);
        String cnh = primeiro(d.motoristaCnh, mesmoMotorista ? base.getCnh() : null);
        if (atual == null || !mesmoMotorista
                || (!Entrada.vazio(d.motoristaCnh) && !d.motoristaCnh.equals(base.getCnh()))) {
            Entrada.digitos(d.motoristaCnh, "CNH do motorista", 11);
        }
        LocalDate nascimento = valorData(d.motoristaNascimento, "Data de nascimento",
                mesmoMotorista ? base.getDataNascimento() : null);
        LocalDate emissao = valorData(d.motoristaEmissaoCnh, "Emissão da CNH",
                mesmoMotorista ? base.getDataEmissaoCnh() : null);
        LocalDate validade = valorData(d.motoristaValidadeCnh, "Validade da CNH",
                mesmoMotorista ? base.getDataValidadeCnh() : null);

        obrigatorio(mNome, "Motorista - Nome");
        obrigatorio(cnh, "CNH");
        if (nascimento == null || emissao == null || validade == null) {
            throw new IllegalArgumentException("Informe nascimento, emissão e validade da CNH do motorista.");
        }
        if (emissao.isBefore(nascimento) || validade.isBefore(emissao)) {
            throw new IllegalArgumentException("Datas da CNH inconsistentes.");
        }
        LocalDate hoje = LocalDate.now();
        if (!nascimento.plusYears(25).isBefore(hoje)) {
            throw new IllegalArgumentException(
                    "A data de nascimento do motorista não atende aos requisitos legais.");
        }
        if (emissao.isAfter(hoje)) {
            throw new IllegalArgumentException("A data de emissão da CNH não pode ser futura.");
        }
        if (validade.isBefore(hoje)) {
            throw new IllegalArgumentException("A data de validade da CNH está vencida.");
        }

        Motorista motorista = new Motorista(mCpf, mNome, cnh, nascimento, emissao, validade, mCartao);
        String senhaObjeto = senha != null ? senha : "";
        return new Cliente(cpf, nome, cartao, id, senhaObjeto, email, motorista);
    }

    private static LocalDate valorData(String digitado, String campo, LocalDate atual) {
        LocalDate d = data(digitado, campo);
        return d != null ? d : atual;
    }

    private static void validarEmail(String email) {
        if (email == null || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
    }
}
