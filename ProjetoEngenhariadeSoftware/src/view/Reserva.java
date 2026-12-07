package view;

import controller.DadosCarro;
import controller.DadosCliente;
import controller.DadosFilial;
import controller.Entrada;
import controller.FrotaController;
import controller.ReservaController;
import controller.UsuarioController;
import dao.Conexao;
import dao.ContratoDAO;
import dao.NfsDAO;
import dao.ReservaDAO;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import model.Carro;
import model.Cliente;
import model.Contrato;
import model.Filial;
import model.Funcionario;
import model.NFS;

public class Reserva {
    private static final String TITULO = "Reserva";

    static UsuarioController usuarios;
    static FrotaController frota;
    static ReservaController reservas;

    static boolean clienteCadastrado(String login) {
        return usuarios.usuarioCadastrado(login);
    }

    static boolean carroDisponivel(String chassi) {
        return reservas.carroDisponivel(chassi);
    }

    static boolean clienteEhOMotorista() {
        return reservas.clienteEhOMotorista();
    }

    static void info(String mensagem) {
        JOptionPane.showMessageDialog(null, mensagem, TITULO, JOptionPane.INFORMATION_MESSAGE);
    }

    static void erro(String mensagem) {
        JOptionPane.showMessageDialog(null, mensagem, "Atenção", JOptionPane.WARNING_MESSAGE);
    }

    static boolean confirmar(String mensagem, String titulo) {
        return JOptionPane.showConfirmDialog(null, mensagem, titulo, JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    static boolean executar(Runnable acao) {
        try {
            acao.run();
            return true;
        } catch (RuntimeException e) {
            erro(mensagemDe(e));
            return false;
        }
    }

    static <T> T tentar(Supplier<T> acao) {
        try {
            return acao.get();
        } catch (RuntimeException e) {
            erro(mensagemDe(e));
            return null;
        }
    }

    static String mensagemDe(RuntimeException e) {
        return e.getMessage() == null ? "Erro inesperado: " + e.getClass().getSimpleName() : e.getMessage();
    }

    static void mostrarLista(String titulo, List<String> linhas, String vazio) {
        if (linhas.isEmpty()) {
            info(vazio);
            return;
        }
        JTextArea texto = new JTextArea(String.join("\n\n", linhas));
        texto.setEditable(false);
        texto.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane rolagem = new JScrollPane(texto);
        rolagem.setPreferredSize(new Dimension(620, Math.min(420, 60 + linhas.size() * 60)));
        JOptionPane.showMessageDialog(null, rolagem, titulo, JOptionPane.PLAIN_MESSAGE);
    }

    static String descricao(Carro c) {
        return c.getModelo() + " (" + c.getMarca() + " " + c.getAno() + ", " + c.getCor() + ")"
                + " - placa " + c.getPlaca() + " - grupo " + c.getGrupo();
    }

    static String detalhes(Carro c) {
        return descricao(c) + "\n  Chassi: " + c.getChassi() + " | Estado: " + c.getEstado()
                + " | Km: " + c.getQuilometragem()
                + " | Filial: " + (c.getFilial() == null ? "-" : c.getFilial().getCnpj());
    }

    static String detalhes(Cliente c) {
        return "Nome: " + c.getNome() + "\nCPF: " + c.getCpf() + "\nID (login): " + c.getId()
                + "\nE-mail: " + c.getEmail() + "\nCartão: " + valor(c.getNumeroCartao())
                + (c.isBloqueado() ? "\nSITUAÇÃO: BLOQUEADO" : "")
                + "\nMotorista: " + c.getMotorista().getNome() + " (CPF " + c.getMotorista().getCpf()
                + ", CNH " + c.getMotorista().getCnh() + ", validade "
                + Entrada.formatar(c.getMotorista().getDataValidadeCnh()) + ")";
    }

    static String detalhes(Filial f) {
        return "CNPJ: " + f.getCnpj() + (f.isPrincipal() ? "  [PRINCIPAL]" : "")
                + "\n  Endereço: " + f.getEndereco()
                + "\n  Gerente: " + (f.getGerente() == null ? "-"
                : f.getGerente().getNome() + " (CPF " + f.getGerente().getCpf() + ")")
                + "\n  Carros: " + f.getCarros().size() + " de " + Filial.CAPACIDADE_MAXIMA_CARROS;
    }

    static String detalhes(ReservaDAO.Registro r) {
        return "Reserva nº " + r.id() + " - " + r.status()
                + "\n  Grupo " + r.grupo() + " | Carro (chassi): " + valor(r.carroChassi())
                + "\n  " + Entrada.formatar(r.dataRetirada()) + " até " + Entrada.formatar(r.dataDevolucao())
                + " | " + r.kmPrevistos() + " km previstos | " + Entrada.moeda(r.valor());
    }

    static String detalhes(ContratoDAO.Registro c) {
        return "Contrato nº " + c.id() + " (reserva " + c.reservaId() + ") - " + (c.ativo() ? "ATIVO" : "CANCELADO")
                + "\n  " + c.nome() + " - CPF " + c.cpf() + " | Filial " + valor(c.cnpj())
                + "\n  Carro " + c.carroChassi() + " | " + c.periodoDias() + " dia(s) | "
                + Entrada.moeda(c.valor()) + " | " + c.formaPagamento();
    }

    static String detalhes(NfsDAO.Registro n) {
        return "NFS nº " + n.id() + " (reserva " + n.reservaId() + ") - " + Entrada.formatar(n.data())
                + "\n  CPF " + n.cpf() + " | CNPJ " + valor(n.cnpj()) + " | " + Entrada.moeda(n.valor())
                + " | " + n.formaPagamento() + " | " + valor(n.banco());
    }

    static String detalhes(NFS n) {
        return "Nota Fiscal de Serviço\nCPF: " + n.getCpf() + "\nCNPJ da filial: " + n.getCnpj()
                + "\nValor: " + Entrada.moeda(n.getValor()) + "\nForma de pagamento: " + n.getFormaPagamento()
                + "\nBanco: " + n.getBanco() + "\nData: " + Entrada.formatar(n.getData());
    }

    static String valor(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    static boolean telaBemVindo() {
        String[] opcoes = {"Acessar", "Sair"};
        int escolha = JOptionPane.showOptionDialog(
                null,
                "Bem-vindo ao Sistema de Reserva de Carros Você-Aluga! \nClique em Acessar para entrar ou Sair para encerrar o programa.",
                "Sistema Você-Aluga",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.INFORMATION_MESSAGE,
                null,
                opcoes,
                opcoes[0]);

        return escolha == 0;
    }

    static final int LOGIN = 0;
    static final int CADASTRAR = 1;
    static final int CANCELAR = 2;

    static String nomeUsuario = "";
    static String senhaUsuario = "";

    static int logar() {
        String[] opcoes = {"Login", "Cadastrar", "Cancelar"};

        while (true) {
            JTextField campoNome = new JTextField(15);
            JPasswordField campoSenha = new JPasswordField(15);

            JPanel painel = new JPanel(new GridLayout(2, 2, 5, 5));
            painel.add(new JLabel("Usuário (CPF ou ID):"));
            painel.add(campoNome);
            painel.add(new JLabel("Senha:"));
            painel.add(campoSenha);

            int escolha = JOptionPane.showOptionDialog(
                    null,
                    painel,
                    "Logar no sistema",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    opcoes,
                    opcoes[0]);

            if (escolha == JOptionPane.CLOSED_OPTION || escolha == CANCELAR) {
                return CANCELAR;
            }

            if (escolha == LOGIN && campoNome.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(null, "O campo usuário não pode ficar em branco.",
                        "Campo obrigatório", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            nomeUsuario = campoNome.getText().trim();
            senhaUsuario = new String(campoSenha.getPassword());

            return escolha;
        }
    }

    static boolean cadastrarCliente() {
        DadosCliente digitado = null;
        while (true) {
            DadosCliente dados = formularioCliente("Cadastrar cliente", null, digitado);
            if (dados == null) {
                return false;
            }
            digitado = dados;
            Cliente c = tentar(() -> usuarios.cadastrarCliente(dados));
            if (c != null) {
                info("Cliente " + c.getNome() + " cadastrado com sucesso!\nSeu login é \"" + c.getId()
                        + "\" (ou o CPF).");
                return true;
            }
        }
    }

    static DadosCliente formularioCliente(String titulo, Cliente atual, DadosCliente anterior) {
        String[] rotulos = {
                "CPF (11 dígitos, sem espaços)", "Nome", "Número do cartão", "ID (login)",
                atual == null ? "Senha" : "Nova senha (opcional)",
                "E-mail",
                "Motorista - CPF (11 dígitos; em branco = próprio cliente)", "Motorista - Nome",
                "Motorista - CNH (11 dígitos)", "Motorista - nascimento (dd/mm/aaaa)",
                "Motorista - emissão da CNH (dd/mm/aaaa)", "Motorista - validade da CNH (dd/mm/aaaa)",
                "Motorista - cartão"
        };
        boolean[] senha = new boolean[rotulos.length];
        senha[4] = true;

        String[] iniciais = null;
        if (anterior != null) {
            iniciais = new String[]{anterior.cpf, anterior.nome, anterior.numeroCartao, anterior.id, "",
                    anterior.email, anterior.motoristaCpf, anterior.motoristaNome, anterior.motoristaCnh,
                    anterior.motoristaNascimento, anterior.motoristaEmissaoCnh, anterior.motoristaValidadeCnh,
                    anterior.motoristaCartao};
        } else if (atual != null) {
            var m = atual.getMotorista();
            boolean proprio = m.getCpf().equals(atual.getCpf());
            iniciais = new String[]{atual.getCpf(), atual.getNome(), atual.getNumeroCartao(), atual.getId(), "",
                    atual.getEmail(), proprio ? "" : m.getCpf(), proprio ? "" : m.getNome(), m.getCnh(),
                    Entrada.formatar(m.getDataNascimento()), Entrada.formatar(m.getDataEmissaoCnh()),
                    Entrada.formatar(m.getDataValidadeCnh()), proprio ? "" : m.getNumeroCartao()};
        }

        String[] v = telaCampos(titulo, rotulos, null, senha, iniciais);
        if (v == null) {
            return null;
        }

        DadosCliente d = new DadosCliente();
        d.cpf = v[0];
        d.nome = v[1];
        d.numeroCartao = v[2];
        d.id = v[3];
        d.senha = v[4];
        d.email = v[5];
        d.motoristaCpf = v[6];
        d.motoristaNome = v[7];
        d.motoristaCnh = v[8];
        d.motoristaNascimento = v[9];
        d.motoristaEmissaoCnh = v[10];
        d.motoristaValidadeCnh = v[11];
        d.motoristaCartao = v[12];
        return d;
    }

    static String[] telaCampos(String titulo, String[] rotulos, String[][] opcoes, boolean[] senha,
                               String[] iniciais) {
        JComponent[] campos = new JComponent[rotulos.length];
        JPanel painel = new JPanel(new GridLayout(0, 2, 5, 5));

        for (int i = 0; i < rotulos.length; i++) {
            String inicial = iniciais == null || iniciais[i] == null ? "" : iniciais[i];
            if (opcoes != null && opcoes[i] != null) {
                JComboBox<String> combo = new JComboBox<>(opcoes[i]);
                if (!inicial.isEmpty()) {
                    combo.setSelectedItem(inicial);
                }
                campos[i] = combo;
            } else if (senha != null && senha[i]) {
                campos[i] = new JPasswordField(inicial, 20);
            } else {
                campos[i] = new JTextField(inicial, 20);
            }
            painel.add(new JLabel(rotulos[i] + ":"));
            painel.add(campos[i]);
        }

        String[] botoes = {"Salvar", "Cancelar"};
        int escolha = JOptionPane.showOptionDialog(
                null,
                painel,
                titulo,
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                botoes,
                botoes[0]);

        if (escolha != 0) {
            return null;
        }

        String[] valores = new String[rotulos.length];
        for (int i = 0; i < rotulos.length; i++) {
            if (campos[i] instanceof JComboBox<?> combo) {
                Object item = combo.getSelectedItem();
                valores[i] = item == null ? "" : item.toString();
            } else if (campos[i] instanceof JPasswordField pw) {
                valores[i] = new String(pw.getPassword());
            } else {
                valores[i] = ((JTextField) campos[i]).getText();
            }
        }
        return valores;
    }

    static String perguntar(String mensagem, String titulo) {
        String v = JOptionPane.showInputDialog(null, mensagem, titulo, JOptionPane.QUESTION_MESSAGE);
        return v == null || v.isBlank() ? null : v.trim();
    }

    static int escolherDaLista(String mensagem, String titulo, List<String> opcoes) {
        if (opcoes.isEmpty()) {
            return -1;
        }
        JComboBox<String> combo = new JComboBox<>(opcoes.toArray(new String[0]));
        JPanel painel = new JPanel(new BorderLayout(5, 5));
        painel.add(new JLabel(mensagem), BorderLayout.NORTH);
        painel.add(combo, BorderLayout.CENTER);
        int r = JOptionPane.showConfirmDialog(null, painel, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        return r == JOptionPane.OK_OPTION ? combo.getSelectedIndex() : -1;
    }

    static String[] cnpjsDasFiliais(boolean comVazio) {
        List<String> lista = new ArrayList<>();
        if (comVazio) {
            lista.add("");
        }
        frota.listarFiliais().forEach(f -> lista.add(f.getCnpj()));
        return lista.toArray(new String[0]);
    }

    static void verPerfil() {
        Cliente c = usuarios.getClienteLogado();
        Funcionario f = usuarios.getFuncionarioLogado();
        if (c != null) {
            info(detalhes(c));
        } else if (f != null) {
            info("Nome: " + f.getNome() + "\nCPF: " + f.getCpf() + "\nID (login): " + f.getId()
                    + "\nE-mail: " + f.getEmail() + "\nCargo: " + valor(f.getCargo()));
        }
    }

    static void editarPerfil() {
        if (usuarios.getClienteLogado() != null) {
            DadosCliente novo = formularioCliente("Editar meu perfil", usuarios.getClienteLogado(), null);
            if (novo != null && executar(() -> usuarios.editarMeuPerfil(novo))) {
                info("Perfil atualizado.");
            }
            return;
        }
        Funcionario f = usuarios.getFuncionarioLogado();
        if (f == null) {
            return;
        }
        String[] rotulos = {"Nome", "Número do cartão", "E-mail", "Nova senha (opcional)"};
        boolean[] senha = {false, false, false, true};
        String[] v = telaCampos("Editar meu perfil", rotulos, null, senha,
                new String[]{f.getNome(), f.getNumeroCartao(), f.getEmail(), ""});
        if (v != null && executar(() -> usuarios.editarPerfilFuncionario(v[0], v[1], v[2], v[3]))) {
            info("Perfil atualizado.");
        }
    }

    static int menuVertical(String titulo, String mensagem, String[] opcoes) {
        final int[] resultado = {-1};

        JDialog dialogo = new JDialog((java.awt.Frame) null, titulo, true);
        dialogo.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel botoes = new JPanel(new GridLayout(opcoes.length, 1, 5, 5));
        for (int i = 0; i < opcoes.length; i++) {
            final int indice = i;
            JButton botao = new JButton(opcoes[i]);
            botao.addActionListener(e -> {
                resultado[0] = indice;
                dialogo.dispose();
            });
            botoes.add(botao);
        }

        dialogo.setLayout(new BorderLayout(10, 10));
        ((JComponent) dialogo.getContentPane()).setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        dialogo.add(new JLabel("<html>" + mensagem.replace("\n", "<br>") + "</html>"), BorderLayout.NORTH);
        dialogo.add(botoes, BorderLayout.CENTER);

        dialogo.pack();
        dialogo.setLocationRelativeTo(null);
        dialogo.setVisible(true);
        return resultado[0];
    }

    static void menuCliente() {
        String[] opcoes = {
                "Fazer reserva",
                "Ver carros A",
                "Ver carros B",
                "Ver carros C",
                "Ver minhas reservas",
                "Ver meus contratos",
                "Ver minhas notas fiscais",
                "Ver meu perfil",
                "Editar meu perfil",
                "Logoff"
        };
        final int LOGOFF = opcoes.length - 1;

        while (true) {
            Cliente cliente = usuarios.getClienteLogado();
            int escolha = menuVertical("Menu do cliente", "Olá, " + cliente.getNome() + "!\nO que deseja fazer?",
                    opcoes);

            if (escolha < 0 || escolha == LOGOFF) {
                usuarios.logoff();
                return;
            }
            String cpf = cliente.getCpf();
            switch (escolha) {
                case 0 -> fluxoReserva();
                case 1, 2, 3 -> verCarros(Carro.Grupo.values()[escolha - 1]);
                case 4 -> mostrarLista("Minhas reservas",
                        reservas.reservasDoCliente(cpf).stream().map(Reserva::detalhes).toList(),
                        "Você ainda não tem reservas.");
                case 5 -> mostrarLista("Meus contratos",
                        reservas.contratosDoCliente(cpf).stream().map(Reserva::detalhes).toList(),
                        "Você ainda não tem contratos.");
                case 6 -> mostrarLista("Minhas notas fiscais",
                        reservas.notasDoCliente(cpf).stream().map(Reserva::detalhes).toList(),
                        "Você ainda não tem notas fiscais.");
                case 7 -> verPerfil();
                case 8 -> editarPerfil();
                default -> { }
            }
        }
    }

    static void verCarros(Carro.Grupo grupo) {
        String diaria = Entrada.moeda(reservas.tarifaDiaria(grupo.name()));
        mostrarLista("Carros do grupo " + grupo + " - diária " + diaria,
                frota.listarCarros(grupo).stream().map(Reserva::detalhes).toList(),
                "Nenhum carro cadastrado no grupo " + grupo + ".");
    }

    static void menuFuncionario() {
        String[] opcoes = {
                "Modificar carros",
                "Modificar contratos",
                "Modificar filial",
                "Modificar cliente",
                "Registrar devolução",
                "Ver meu perfil",
                "Editar meu perfil",
                "Logoff"
        };
        while (true) {
            int escolha = menuVertical("Funcionário", "Área do funcionário.\nO que deseja fazer?", opcoes);

            switch (escolha) {
                case 0 -> menuModificar("carro");
                case 1 -> menuModificar("contrato");
                case 2 -> menuModificar("filial");
                case 3 -> menuModificar("cliente");
                case 4 -> registrarDevolucao();
                case 5 -> verPerfil();
                case 6 -> editarPerfil();
                default -> {
                    usuarios.logoff();
                    return;
                }
            }
        }
    }

    static void menuModificar(String entidade) {
        boolean contratos = "contrato".equals(entidade);
        String[] opcoes = contratos
                ? new String[]{"Cancelar contrato", "Editar contrato", "Ver contrato", "Voltar"}
                : new String[]{"Adicionar " + entidade, "Remover " + entidade, "Editar " + entidade,
                        "Ver " + entidade, "Voltar"};
        String titulo = "Modificar " + entidade;
        while (true) {
            int escolha = JOptionPane.showOptionDialog(
                    null,
                    "Escolha uma opção:",
                    titulo,
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    opcoes,
                    opcoes[0]);

            if (escolha < 0 || escolha == opcoes.length - 1) {
                return;
            }
            switch (entidade) {
                case "carro" -> acaoCarro(escolha);
                case "contrato" -> acaoContrato(escolha + 1);
                case "filial" -> acaoFilial(escolha);
                case "cliente" -> acaoCliente(escolha);
                default -> info(opcoes[escolha] + " (ainda não implementado).");
            }
        }
    }

    static final int ADICIONAR = 0;
    static final int REMOVER = 1;
    static final int EDITAR = 2;
    static final int VER = 3;

    static DadosCarro formularioCarro(String titulo, Carro atual) {
        String[] rotulos = {
                "Chassi (17 caracteres)", "Placa (7 caracteres)", "Cor", "Modelo", "Ano", "Marca",
                "Grupo", "Estado (obrigatório)", "Filial (CNPJ)", "Quilometragem"
        };
        String[][] opcoes = new String[rotulos.length][];
        opcoes[6] = new String[]{"", "A", "B", "C"};
        opcoes[7] = new String[]{"DISPONIVEL", "ALUGADO", "EM_MANUTENCAO", "INDISPONIVEL"};
        opcoes[8] = cnpjsDasFiliais(true);

        String[] iniciais = atual == null ? null : new String[]{
                atual.getChassi(), atual.getPlaca(), atual.getCor(), atual.getModelo(),
                String.valueOf(atual.getAno()), atual.getMarca(), atual.getGrupo().name(),
                atual.getEstado().name(), atual.getFilial() == null ? "" : atual.getFilial().getCnpj(),
                String.valueOf(atual.getQuilometragem())};

        String[] v = telaCampos(titulo, rotulos, opcoes, null, iniciais);
        if (v == null) {
            return null;
        }
        DadosCarro c = new DadosCarro();
        c.chassi = v[0];
        c.placa = v[1];
        c.cor = v[2];
        c.modelo = v[3];
        c.ano = v[4];
        c.marca = v[5];
        c.grupo = v[6];
        c.estado = v[7];
        c.filialCnpj = v[8];
        c.quilometragem = v[9];
        return c;
    }

    static void acaoCarro(int acao) {
        switch (acao) {
            case ADICIONAR -> {
                DadosCarro d = formularioCarro("Adicionar carro", null);
                if (d != null && executar(() -> frota.adicionarCarro(d))) {
                    info("Carro adicionado.");
                }
            }
            case REMOVER -> {
                String chassi = perguntar("Chassi do carro a remover:", "Remover carro");
                Carro c = chassi == null ? null : tentar(() -> frota.buscarCarro(chassi));
                if (c != null && confirmar("Remover " + descricao(c) + "?", "Remover carro")
                        && executar(() -> frota.removerCarro(chassi))) {
                    info("Carro removido.");
                }
            }
            case EDITAR -> {
                String chassi = perguntar("Chassi do carro a editar:", "Editar carro");
                Carro c = chassi == null ? null : tentar(() -> frota.buscarCarro(chassi));
                if (c == null) {
                    return;
                }
                DadosCarro d = formularioCarro("Editando carro", c);
                if (d != null && executar(() -> reservas.editarCarro(chassi, d))) {
                    info("Dados do carro atualizados.");
                }
            }
            case VER -> mostrarLista("Carros", frota.listarCarros().stream().map(Reserva::detalhes).toList(),
                    "Nenhum carro cadastrado.");
            default -> { }
        }
    }

    static void acaoContrato(int acao) {
        switch (acao) {
            case REMOVER -> {
                String id = perguntar("Número do contrato a cancelar:", "Cancelar contrato");
                ContratoDAO.Registro c = id == null ? null : tentar(() -> reservas.buscarContrato(id));
                if (c != null && confirmar(detalhes(c) + "\n\nCancelar este contrato?", "Cancelar contrato")
                        && executar(() -> reservas.definirContratoAtivo(id, false))) {
                    info("Contrato cancelado.");
                }
            }
            case EDITAR -> {
                String id = perguntar("Número do contrato a editar:", "Editar contrato");
                ContratoDAO.Registro c = id == null ? null : tentar(() -> reservas.buscarContrato(id));
                if (c == null) {
                    return;
                }
                String[] rotulos = {"Contrato", "Ativo"};
                String[][] opcoes = {null, {"Sim", "Não"}};
                String[] v = telaCampos("Editando contrato nº " + c.id(), rotulos, opcoes, null,
                        new String[]{detalhes(c).lines().findFirst().orElse(""), c.ativo() ? "Sim" : "Não"});
                if (v != null && executar(() -> reservas.definirContratoAtivo(id, "Sim".equals(v[1])))) {
                    info("Contrato atualizado.");
                }
            }
            case VER -> mostrarLista("Contratos", reservas.listarContratos().stream().map(Reserva::detalhes).toList(),
                    "Nenhum contrato registrado.");
            default -> { }
        }
    }

    static DadosFilial formularioFilial(String titulo, Filial atual) {
        String[] rotulos = {"CNPJ (14 dígitos)", "Endereço", "Filial principal",
                "Gerente - CPF (11 dígitos)", "Gerente - Nome"};
        String[][] opcoes = new String[rotulos.length][];
        opcoes[2] = new String[]{"", "Sim", "Não"};
        String[] iniciais = atual == null ? null : new String[]{
                atual.getCnpj(), atual.getEndereco(), atual.isPrincipal() ? "Sim" : "Não",
                atual.getGerente() == null ? "" : atual.getGerente().getCpf(),
                atual.getGerente() == null ? "" : atual.getGerente().getNome()};

        String[] v = telaCampos(titulo, rotulos, opcoes, null, iniciais);
        if (v == null) {
            return null;
        }
        DadosFilial f = new DadosFilial();
        f.cnpj = v[0];
        f.endereco = v[1];
        f.principal = v[2];
        f.gerenteCpf = v[3];
        f.gerenteNome = v[4];
        return f;
    }

    static void acaoFilial(int acao) {
        switch (acao) {
            case ADICIONAR -> {
                DadosFilial d = formularioFilial("Adicionar filial", null);
                if (d != null && executar(() -> frota.adicionarFilial(d))) {
                    info("Filial adicionada.");
                }
            }
            case REMOVER -> {
                String cnpj = perguntar("CNPJ da filial a remover:", "Remover filial");
                Filial f = cnpj == null ? null : tentar(() -> frota.buscarFilial(cnpj));
                if (f != null && confirmar("Remover a filial " + f.getCnpj() + "?", "Remover filial")
                        && executar(() -> frota.removerFilial(cnpj))) {
                    info("Filial removida.");
                }
            }
            case EDITAR -> {
                String cnpj = perguntar("CNPJ da filial a editar:", "Editar filial");
                Filial f = cnpj == null ? null : tentar(() -> frota.buscarFilial(cnpj));
                if (f == null) {
                    return;
                }
                DadosFilial d = formularioFilial("Editando filial", f);
                if (d != null && executar(() -> frota.editarFilial(cnpj, d))) {
                    info("Dados da filial atualizados.");
                }
            }
            case VER -> mostrarLista("Filiais", frota.listarFiliais().stream().map(Reserva::detalhes).toList(),
                    "Nenhuma filial cadastrada.");
            default -> { }
        }
    }

    static void acaoCliente(int acao) {
        switch (acao) {
            case ADICIONAR -> {
                DadosCliente d = formularioCliente("Adicionar cliente", null, null);
                if (d != null && executar(() -> usuarios.adicionarCliente(d))) {
                    info("Cliente adicionado.");
                }
            }
            case REMOVER -> {
                String cpf = perguntar("CPF do cliente a remover:", "Remover cliente");
                Cliente c = cpf == null ? null : tentar(() -> usuarios.buscarCliente(cpf));
                if (c != null && confirmar("Remover o cliente " + c.getNome() + "?", "Remover cliente")
                        && executar(() -> usuarios.removerCliente(cpf))) {
                    info("Cliente removido.");
                }
            }
            case EDITAR -> {
                String cpf = perguntar("CPF do cliente a editar:", "Editar cliente");
                Cliente c = cpf == null ? null : tentar(() -> usuarios.buscarCliente(cpf));
                if (c == null) {
                    return;
                }
                DadosCliente d = formularioCliente("Editando cliente " + c.getNome(), c, null);
                if (d != null && executar(() -> usuarios.editarCliente(cpf, d))) {
                    info("Dados do cliente " + c.getNome() + " atualizados.");
                }
            }
            case VER -> mostrarLista("Clientes", usuarios.listarClientes().stream().map(Reserva::detalhes).toList(),
                    "Nenhum cliente cadastrado.");
            default -> { }
        }
    }

    static void registrarDevolucao() {
        List<ReservaDAO.Registro> abertas = reservas.reservasParaDevolucao();
        if (abertas.isEmpty()) {
            info("Não há reservas em execução para devolver nesta sessão.");
            return;
        }
        String[] ids = abertas.stream().map(r -> String.valueOf(r.id())).toArray(String[]::new);
        mostrarLista("Reservas em execução", abertas.stream().map(Reserva::detalhes).toList(), "");

        String[] rotulos = {"Reserva nº", "Km rodados", "Filial de devolução (CNPJ)", "Taxa local (R$)",
                "Taxa de outra filial (R$)"};
        String[][] opcoes = {ids, null, cnpjsDasFiliais(false), null, null};
        String[] v = telaCampos("Registrar devolução", rotulos, opcoes, null,
                new String[]{ids[0], "", "", "0", "0"});
        if (v == null) {
            return;
        }
        ReservaController.DevolucaoConcluida d =
                tentar(() -> reservas.registrarDevolucao(v[0], v[1], v[2], v[3], v[4]));
        if (d != null) {
            info("Devolução da reserva nº " + d.reservaId() + " registrada.\n"
                    + (d.carroLiberado() ? "Carro revisado e liberado." : "Carro encaminhado para MANUTENÇÃO.")
                    + "\nTaxas cobradas (2% de imposto + taxas): " + Entrada.moeda(d.taxas())
                    + "\n\n" + detalhes(d.nfs()));
        }
    }

    static boolean iniciarReserva() {
        String[] rotulos = {"Grupo", "Data de retirada (dd/mm/aaaa)", "Data de devolução (dd/mm/aaaa)",
                "Quilometragem prevista"};
        String[] grupos = new String[Carro.Grupo.values().length];
        for (Carro.Grupo g : Carro.Grupo.values()) {
            grupos[g.ordinal()] = g.name();
        }
        String[][] opcoes = {grupos, null, null, null};
        StringBuilder tarifas = new StringBuilder("Diárias: ");
        for (Carro.Grupo g : Carro.Grupo.values()) {
            tarifas.append(g).append(" = ").append(Entrada.moeda(reservas.tarifaDiaria(g.name()))).append("   ");
        }
        info(tarifas.toString());

        String[] iniciais = {"A", Entrada.formatar(LocalDate.now()), Entrada.formatar(LocalDate.now().plusDays(3)),
                "300"};
        while (true) {
            String[] v = telaCampos("Iniciar reserva", rotulos, opcoes, null, iniciais);
            if (v == null) {
                return false;
            }
            iniciais = v;
            if (executar(() -> reservas.iniciarReserva(usuarios.getClienteLogado(), v[0], v[1], v[2], v[3]))) {
                return true;
            }
        }
    }

    static String escolherCarro() {
        List<Carro> doGrupo = frota.listarCarros(reservas.getGrupoEmAndamento());
        if (doGrupo.isEmpty()) {
            return mostrarCarrosSimilares(null);
        }
        List<String> nomes = doGrupo.stream()
                .map(c -> descricao(c) + (carroDisponivel(c.getChassi()) ? "" : "  [INDISPONÍVEL]"))
                .toList();
        int i = escolherDaLista("Qual carro deseja reservar?", "Escolher Carro", nomes);
        if (i < 0) {
            return null;
        }
        String chassi = doGrupo.get(i).getChassi();

        if (!carroDisponivel(chassi)) {
            return mostrarCarrosSimilares(chassi);
        }
        return chassi;
    }

    static String mostrarCarrosSimilares(String chassi) {
        List<Carro> alternativas = chassi == null ? reservas.carrosDisponiveis() : reservas.alternativas(chassi);
        if (alternativas.isEmpty()) {
            erro("O carro escolhido está indisponível e não há carros similares livres no período.");
            return null;
        }
        Carro.Grupo pedido = reservas.getGrupoEmAndamento();
        List<String> nomes = alternativas.stream()
                .map(c -> descricao(c) + (c.getGrupo() != pedido ? "  [UPGRADE, mesma tarifa]" : ""))
                .toList();
        int i = escolherDaLista("O carro escolhido está indisponível.\nCarros similares disponíveis:",
                "Carros similares", nomes);
        return i < 0 ? null : alternativas.get(i).getChassi();
    }

    static String escolherFormaPagamento() {
        List<String> formas = new ArrayList<>();
        for (model.FormaPagamento f : model.FormaPagamento.values()) {
            formas.add(f.name());
        }
        int i = escolherDaLista("Forma de pagamento:", "Gerar Contrato", formas);
        return i < 0 ? null : formas.get(i);
    }

    static void fluxoReserva() {
        try {
            if (!iniciarReserva()) {
                return;
            }

            String chassi = escolherCarro();
            if (chassi == null) {
                reservas.cancelarReservaEmAndamento();
                return;
            }
            Carro carro = reservas.escolherCarro(chassi);
            info("Carro escolhido: " + descricao(carro));

            if (!clienteEhOMotorista()) {
                var m = reservas.getReservaEmAndamento().getMotorista();
                info("O cliente não é o motorista.\nMotorista cadastrado: " + m.getNome()
                        + " (CNH " + m.getCnh() + ").");
            }

            String forma = escolherFormaPagamento();
            if (forma == null) {
                reservas.cancelarReservaEmAndamento();
                info("Reserva cancelada.");
                return;
            }
            Contrato contrato = reservas.gerarContrato(forma);
            info("Contrato gerado.\n\nCliente: " + contrato.getNome() + " (CPF " + contrato.getCpf() + ")"
                    + "\nCarro: " + descricao(contrato.getCarro())
                    + "\nPeríodo: " + contrato.getPeriodoEmDias() + " dia(s)"
                    + "\nValor: " + Entrada.moeda(contrato.getValor())
                    + "\nForma de pagamento: " + contrato.getFormaPagamento());

            var pagamento = reservas.gerarPagamento();

            if (!confirmar("Confirmar pagamento de " + Entrada.moeda(pagamento.getValor()) + " via "
                    + pagamento.getForma() + "?\n(o prazo para pagar é de 10 minutos)", "Pagamento")) {
                reservas.cancelarReservaEmAndamento();
                info("Pagamento não confirmado.\nContrato cancelado.\nReserva cancelada.");
                return;
            }
            ReservaController.ReservaConcluida r = reservas.confirmarPagamento();

            if (r.entregaImediata()) {
                info("Pagamento confirmado!\nCarro entregue ao cliente.");
            } else {
                info("Pagamento confirmado!\nData de retirada registrada: "
                        + Entrada.formatar(r.reserva().getDataRetirada()));
            }

            info("Estoque atualizado.\n\n" + detalhes(r.nfs()));
            info("Fluxo de reserva concluído! Reserva nº " + r.id() + ".");
        } catch (RuntimeException e) {
            erro(mensagemDe(e));
            reservas.cancelarReservaEmAndamento();
        }
    }

    public static void main(String[] args) {
        Conexao conexao;
        try {
            conexao = new Conexao();
        } catch (RuntimeException e) {
            erro("Não foi possível abrir o banco de dados:\n" + mensagemDe(e));
            return;
        }
        usuarios = new UsuarioController(conexao);
        frota = new FrotaController(conexao);
        reservas = new ReservaController(conexao, frota);

        while (telaBemVindo()) {
            boolean continuarNoLogin = true;
            while (continuarNoLogin) {
                int opcao = logar();

                if (opcao == CANCELAR) {
                    continuarNoLogin = false;
                    continue;
                }

                if (opcao == CADASTRAR) {
                    if (!cadastrarCliente()) {
                        continue;
                    }
                } else {
                    if (!clienteCadastrado(nomeUsuario)) {
                        if (confirmar("Usuário \"" + nomeUsuario + "\" não cadastrado.\nDeseja se cadastrar?",
                                "Cadastrado?") && cadastrarCliente()) {
                            menuCliente();
                        }
                        continue;
                    }
                    UsuarioController.TipoUsuario tipo = tentar(() -> usuarios.login(nomeUsuario, senhaUsuario));
                    if (tipo == null) {
                        continue;
                    }
                    if (tipo == UsuarioController.TipoUsuario.FUNCIONARIO) {
                        menuFuncionario();
                        continue;
                    }
                }

                menuCliente();
            }
        }
        conexao.close();
    }
}
