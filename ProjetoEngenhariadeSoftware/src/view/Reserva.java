package view;

import controller.DadosCarro;
import controller.DadosCliente;
import controller.DadosFilial;
import controller.DadosFuncionario;
import controller.Entrada;
import controller.FrotaController;
import controller.ReservaController;
import controller.UsuarioController;
import dao.Conexao;
import dao.ContratoDAO;
import dao.FuncionarioDAO;
import dao.NfsDAO;
import dao.ReservaDAO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.FontUIResource;
import javax.swing.text.JTextComponent;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import model.Carro;
import model.Cliente;
import model.Contrato;
import model.Filial;
import model.Funcionario;
import model.NFS;

public class Reserva {
    private static final String TITULO = "Reserva";
    private static final String MARCA = "Você-Aluga";
    private static final Dimension PADRAO = new Dimension(960, 680);
    private static final Dimension MINIMO = new Dimension(560, 460);

    private static final Color PRIMARIA = new Color(0x2563EB);
    private static final Color PRIMARIA_ESCURA = new Color(0x1E3A8A);
    private static final Color PRIMARIA_CLARA = new Color(0xDBEAFE);
    private static final Color FUNDO = new Color(0xF3F4F6);
    private static final Color CARTAO = Color.WHITE;
    private static final Color BORDA = new Color(0xE5E7EB);
    private static final Color ZEBRA = new Color(0xF9FAFB);
    private static final Color TEXTO = new Color(0x111827);
    private static final Color TEXTO_SUAVE = new Color(0x6B7280);
    private static final Color SUCESSO = new Color(0x15803D);
    private static final Color ALERTA = new Color(0xB45309);
    private static final Color PERIGO = new Color(0xB91C1C);
    private static final Color SOMBRA = new Color(15, 23, 42, 120);

    private static final Set<String> VERDES = Set.of("DISPONIVEL", "DISPONÍVEL", "ATIVO", "FINALIZADA");
    private static final Set<String> AMARELOS = Set.of("ALUGADO", "EXECUTANDO", "ABERTA", "UPGRADE, MESMA TARIFA");
    private static final Set<String> VERMELHOS = Set.of("EM_MANUTENCAO", "INDISPONIVEL", "INDISPONÍVEL", "CANCELADO",
            "CANCELADA", "BLOQUEADO");
    private static final Set<String> PERIGOSOS = Set.of("Remover", "Cancelar contrato");

    static final String[] COLUNAS_CARRO = {"Modelo", "Marca", "Ano", "Cor", "Placa", "Grupo", "Estado", "Km",
            "Filial", "Chassi"};
    static final String[] COLUNAS_ESCOLHA = {"Modelo", "Marca", "Ano", "Cor", "Placa", "Grupo", "Situação"};
    static final String[] COLUNAS_RESERVA = {"Nº", "Status", "Grupo", "Carro (chassi)", "Retirada", "Devolução",
            "Km previstos", "Valor"};
    static final String[] COLUNAS_CONTRATO = {"Nº", "Reserva", "Situação", "Cliente", "CPF", "Filial",
            "Carro (chassi)", "Dias", "Valor", "Pagamento"};
    static final String[] COLUNAS_NOTA = {"Nº", "Reserva", "Data", "CPF", "CNPJ", "Valor", "Pagamento", "Banco"};
    static final String[] COLUNAS_FILIAL = {"CNPJ", "Endereço", "Principal", "Gerente", "Carros"};
    static final String[] COLUNAS_CLIENTE = {"Nome", "CPF", "Login", "E-mail", "Motorista", "CNH",
            "Validade da CNH", "Situação"};
    static final String[] COLUNAS_FUNCIONARIO = {"Nome", "CPF", "Login", "E-mail", "Cargo", "Filial", "Salário"};

    static UsuarioController usuarios;
    static FrotaController frota;
    static ReservaController reservas;

    static JFrame janela;
    static CompletableFuture<Integer> atual = CompletableFuture.completedFuture(-1);
    static ComponentAdapter ajusteDoMenu;

    static class Fundo extends JPanel {
        Fundo(JComponent caixa) {
            super(new GridBagLayout());
            setOpaque(false);
            setFocusCycleRoot(true);
            add(caixa);
            MouseAdapter bloqueio = new MouseAdapter() {
            };
            addMouseListener(bloqueio);
            addMouseMotionListener(bloqueio);
            addMouseWheelListener(bloqueio);
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(SOMBRA);
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    record Grade(JTable tabela, JComponent componente) {
    }

    static class Centro extends JPanel implements Scrollable {
        Centro(JComponent conteudo) {
            super(new GridBagLayout());
            setOpaque(false);
            add(conteudo);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visivel, int orientacao, int direcao) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visivel, int orientacao, int direcao) {
            return 96;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport v && v.getWidth() > getPreferredSize().width;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() > getPreferredSize().height;
        }
    }

    static class Botao extends JButton {
        private final Color fundo;
        private final Color contorno;

        Botao(String texto, Color fundo, Color frente, Color contorno) {
            super(texto);
            this.fundo = fundo;
            this.contorno = contorno;
            setForeground(frente);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setBorder(BorderFactory.createEmptyBorder(9, 22, 9, 22));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color cor = fundo;
            if (getModel().isPressed()) {
                cor = escurecer(fundo, 0.16f);
            } else if (getModel().isRollover()) {
                cor = escurecer(fundo, 0.07f);
            }
            g2.setColor(cor);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(isFocusOwner() ? PRIMARIA : contorno);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class Cartao extends JPanel {
        Cartao(JComponent conteudo) {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
            add(conteudo, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(CARTAO);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(BORDA);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
        }
    }

    static class CampoTexto extends JTextField {
        private final String dica;

        CampoTexto(String texto, int colunas, String dica) {
            super(texto, colunas);
            this.dica = dica;
            setMargin(new Insets(5, 8, 5, 8));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            pintarDica(g, this, dica);
        }
    }

    static class CampoSenha extends JPasswordField {
        private final String dica;

        CampoSenha(String texto, int colunas, String dica) {
            super(texto, colunas);
            this.dica = dica;
            setMargin(new Insets(5, 8, 5, 8));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            pintarDica(g, this, dica);
        }
    }

    static void pintarDica(Graphics g, JTextComponent campo, String dica) {
        if (dica == null || campo.getDocument().getLength() > 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(TEXTO_SUAVE);
        g2.setFont(campo.getFont());
        FontMetrics fm = g2.getFontMetrics();
        Insets margem = campo.getInsets();
        g2.drawString(dica, margem.left, (campo.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }

    static Color escurecer(Color cor, float fator) {
        return new Color(Math.max(0, (int) (cor.getRed() * (1 - fator))),
                Math.max(0, (int) (cor.getGreen() * (1 - fator))),
                Math.max(0, (int) (cor.getBlue() * (1 - fator))));
    }

    static boolean clienteCadastrado(String login) {
        return usuarios.usuarioCadastrado(login);
    }

    static boolean carroDisponivel(String chassi) {
        return reservas.carroDisponivel(chassi);
    }

    static boolean clienteEhOMotorista() {
        return reservas.clienteEhOMotorista();
    }

    static void aparencia() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignorada) {
        }
        FontUIResource fonte = new FontUIResource("Segoe UI", Font.PLAIN, 14);
        for (String chave : new String[]{"Label.font", "Button.font", "TextField.font", "PasswordField.font",
                "ComboBox.font", "Table.font", "TableHeader.font", "List.font", "ToolTip.font"}) {
            UIManager.put(chave, fonte);
        }
    }

    static void naTela(Runnable acao) {
        if (SwingUtilities.isEventDispatchThread()) {
            acao.run();
            return;
        }
        try {
            SwingUtilities.invokeAndWait(acao);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        }
    }

    static JFrame janela() {
        if (janela == null) {
            naTela(() -> {
                JFrame j = new JFrame(MARCA);
                j.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                j.setMinimumSize(MINIMO);
                Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
                j.setSize(Math.min(area.width, PADRAO.width), Math.min(area.height, PADRAO.height));
                j.setLocationRelativeTo(null);
                j.getRootPane().registerKeyboardAction(e -> responder(-1),
                        KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
                j.setVisible(true);
                janela = j;
            });
        }
        return janela;
    }

    static void responder(int valor) {
        atual.complete(valor);
    }

    static void encerrar() {
        if (janela != null) {
            naTela(janela::dispose);
        }
    }

    static String html(String texto, boolean centralizado) {
        String corpo = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        return "<html>" + (centralizado ? "<div style='text-align:center'>" + corpo + "</div>" : corpo) + "</html>";
    }

    static JLabel rotulo(String texto, Color cor, float aumento, boolean negrito) {
        JLabel rotulo = new JLabel(texto, SwingConstants.CENTER);
        rotulo.setForeground(cor);
        Font base = rotulo.getFont();
        rotulo.setFont(base.deriveFont(negrito ? Font.BOLD : Font.PLAIN, base.getSize2D() + aumento));
        return rotulo;
    }

    static JButton botao(String texto, boolean principal) {
        if (PERIGOSOS.contains(texto)) {
            return new Botao(texto, PERIGO, Color.WHITE, PERIGO);
        }
        if (principal) {
            return new Botao(texto, PRIMARIA, Color.WHITE, PRIMARIA);
        }
        return new Botao(texto, CARTAO, TEXTO, BORDA);
    }

    static JPanel cartao(JComponent conteudo) {
        return new Cartao(conteudo);
    }

    static JScrollPane rolagem(JComponent conteudo) {
        JScrollPane rolagem = new JScrollPane(new Centro(conteudo));
        rolagem.setBorder(BorderFactory.createEmptyBorder());
        rolagem.setOpaque(false);
        rolagem.getViewport().setOpaque(false);
        return rolagem;
    }

    static String usuarioLogado() {
        if (usuarios == null) {
            return "Sistema de Reserva de Carros";
        }
        Cliente c = usuarios.getClienteLogado();
        if (c != null) {
            return c.getNome() + "   ·   Cliente";
        }
        Funcionario f = usuarios.getFuncionarioLogado();
        return f != null ? f.getNome() + "   ·   Funcionário" : "Sistema de Reserva de Carros";
    }

    static JPanel barraSuperior() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(PRIMARIA_ESCURA);
        barra.setBorder(BorderFactory.createEmptyBorder(12, 24, 12, 24));
        barra.add(rotulo(MARCA, Color.WHITE, 4, true), BorderLayout.WEST);
        barra.add(rotulo(usuarioLogado(), PRIMARIA_CLARA, 0, false), BorderLayout.EAST);
        return barra;
    }

    static JPanel cabecalho(String titulo, String subtitulo) {
        JPanel topo = new JPanel(new GridLayout(0, 1, 0, 4));
        topo.setOpaque(false);
        topo.add(rotulo(titulo, TEXTO, 10, true));
        if (subtitulo != null) {
            topo.add(rotulo(html(subtitulo, true), TEXTO_SUAVE, 0, false));
        }
        return topo;
    }

    static JPanel rodape(String[] botoes, CompletableFuture<Integer> resposta, boolean comPadrao) {
        JPanel rodape = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        rodape.setOpaque(false);
        for (int i = 0; i < botoes.length; i++) {
            final int indice = i;
            JButton botao = botao(botoes[i], i == 0 && comPadrao);
            botao.addActionListener(e -> resposta.complete(indice));
            rodape.add(botao);
        }
        return rodape;
    }

    static JButton botaoPadrao(JPanel rodape, boolean comPadrao) {
        return comPadrao && rodape != null && rodape.getComponentCount() > 0 ? (JButton) rodape.getComponent(0) : null;
    }

    static Component primeiroCampo(Component c) {
        if (c instanceof JTextField || c instanceof JComboBox || c instanceof JTable || c instanceof JButton) {
            return c;
        }
        if (c instanceof Container container) {
            for (Component filho : container.getComponents()) {
                Component achado = primeiroCampo(filho);
                if (achado != null) {
                    return achado;
                }
            }
        }
        return null;
    }

    static int tela(String titulo, String subtitulo, JComponent conteudo, boolean preencher, String[] botoes) {
        return tela(titulo, subtitulo, conteudo, preencher, botoes, true);
    }

    static int tela(String titulo, String subtitulo, JComponent conteudo, boolean preencher, String[] botoes,
                    boolean comPadrao) {
        JFrame j = janela();
        CompletableFuture<Integer> resposta = new CompletableFuture<>();

        JPanel corpo = new JPanel(new BorderLayout(0, 18));
        corpo.setBackground(FUNDO);
        corpo.setBorder(BorderFactory.createEmptyBorder(22, 28, 20, 28));
        corpo.add(cabecalho(titulo, subtitulo), BorderLayout.NORTH);
        corpo.add(preencher ? cartao(conteudo) : rolagem(cartao(conteudo)), BorderLayout.CENTER);
        JPanel rodape = null;
        if (botoes.length > 0) {
            rodape = rodape(botoes, resposta, comPadrao);
            corpo.add(rodape, BorderLayout.SOUTH);
        }
        JButton padrao = botaoPadrao(rodape, comPadrao);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(barraSuperior(), BorderLayout.NORTH);
        raiz.add(corpo, BorderLayout.CENTER);
        naTela(() -> {
            atual = resposta;
            j.getGlassPane().setVisible(false);
            j.setTitle(titulo.equals(MARCA) ? MARCA : titulo + " - " + MARCA);
            j.setContentPane(raiz);
            j.getRootPane().setDefaultButton(padrao);
            j.revalidate();
            j.repaint();
            Component campo = primeiroCampo(conteudo);
            if (campo != null) {
                campo.requestFocusInWindow();
            }
        });
        return resposta.join();
    }

    static int aviso(String titulo, String mensagem, String icone, String[] botoes) {
        return caixa(titulo, mensagem, icone, null, botoes);
    }

    static int caixa(String titulo, String mensagem, String icone, JComponent extra, String[] botoes) {
        JFrame j = janela();
        CompletableFuture<Integer> resposta = new CompletableFuture<>();

        JLabel simbolo = new JLabel(UIManager.getIcon(icone));
        simbolo.setVerticalAlignment(SwingConstants.TOP);

        JPanel texto = new JPanel(new BorderLayout(0, 8));
        texto.setOpaque(false);
        JLabel cabecalho = rotulo(titulo, TEXTO, 3, true);
        cabecalho.setHorizontalAlignment(SwingConstants.LEFT);
        texto.add(cabecalho, BorderLayout.NORTH);
        JLabel corpo = new JLabel(htmlCaixa(mensagem));
        corpo.setForeground(TEXTO);
        texto.add(corpo, BorderLayout.CENTER);
        if (extra != null) {
            JPanel campo = new JPanel(new BorderLayout());
            campo.setOpaque(false);
            campo.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
            campo.add(extra, BorderLayout.CENTER);
            texto.add(campo, BorderLayout.SOUTH);
        }

        JPanel rodape = rodape(botoes, resposta, true);
        JPanel conteudo = new JPanel(new BorderLayout(18, 22));
        conteudo.setOpaque(false);
        conteudo.add(simbolo, BorderLayout.WEST);
        conteudo.add(texto, BorderLayout.CENTER);
        conteudo.add(rodape, BorderLayout.SOUTH);
        Fundo fundo = new Fundo(new Cartao(conteudo));
        JButton padrao = botaoPadrao(rodape, true);

        CompletableFuture<Integer> anterior = atual;
        JButton[] padraoAnterior = new JButton[1];
        naTela(() -> {
            padraoAnterior[0] = j.getRootPane().getDefaultButton();
            atual = resposta;
            j.setGlassPane(fundo);
            fundo.setVisible(true);
            j.getRootPane().setDefaultButton(padrao);
            Component foco = primeiroCampo(conteudo);
            if (foco != null) {
                foco.requestFocusInWindow();
            }
        });
        int r = resposta.join();
        naTela(() -> {
            fundo.setVisible(false);
            atual = anterior;
            j.getRootPane().setDefaultButton(padraoAnterior[0]);
        });
        return r;
    }

    static String htmlCaixa(String texto) {
        String corpo = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\n", "<br>");
        return "<html><div style='width:360px'>" + corpo + "</div></html>";
    }

    static void info(String mensagem) {
        aviso(TITULO, mensagem, "OptionPane.informationIcon", new String[]{"OK"});
    }

    static void erro(String mensagem) {
        aviso("Atenção", mensagem, "OptionPane.warningIcon", new String[]{"OK"});
    }

    static boolean confirmar(String mensagem, String titulo) {
        return aviso(titulo, mensagem, "OptionPane.questionIcon", new String[]{"Sim", "Não"}) == 0;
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

    static Color corStatus(Object valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.toString().toUpperCase();
        if (VERDES.contains(texto)) {
            return SUCESSO;
        }
        if (AMARELOS.contains(texto)) {
            return ALERTA;
        }
        return VERMELHOS.contains(texto) ? PERIGO : null;
    }

    static Grade grade(String[] colunas, List<Object[]> linhas, boolean selecionarPrimeira) {
        DefaultTableModel modelo = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int coluna) {
                Object primeiro = getRowCount() == 0 ? null : getValueAt(0, coluna);
                return primeiro == null ? Object.class : primeiro.getClass();
            }
        };
        linhas.forEach(modelo::addRow);

        JTable tabela = new JTable(modelo) {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getParent() == null || getPreferredSize().width < getParent().getWidth();
            }
        };
        TableRowSorter<DefaultTableModel> ordenador = new TableRowSorter<>(modelo);
        tabela.setRowSorter(ordenador);
        tabela.setFillsViewportHeight(true);
        tabela.setRowHeight(tabela.getFontMetrics(tabela.getFont()).getHeight() + 16);
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setShowGrid(false);
        tabela.setSelectionBackground(PRIMARIA_CLARA);
        tabela.setSelectionForeground(TEXTO);
        tabela.setIntercellSpacing(new Dimension(0, 0));
        tabela.getTableHeader().setReorderingAllowed(false);
        tabela.getTableHeader().setFont(tabela.getTableHeader().getFont().deriveFont(Font.BOLD));
        if (tabela.getTableHeader().getDefaultRenderer() instanceof JLabel cabecalho) {
            cabecalho.setHorizontalAlignment(SwingConstants.CENTER);
        }

        DefaultTableCellRenderer celula = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean selecionada, boolean foco,
                                                           int linha, int coluna) {
                super.getTableCellRendererComponent(t, valor, selecionada, false, linha, coluna);
                setHorizontalAlignment(SwingConstants.CENTER);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                Color cor = corStatus(valor);
                setFont(cor == null ? t.getFont() : t.getFont().deriveFont(Font.BOLD));
                if (!selecionada) {
                    setBackground(linha % 2 == 0 ? CARTAO : ZEBRA);
                    setForeground(cor == null ? TEXTO : cor);
                }
                return this;
            }
        };
        for (int c = 0; c < tabela.getColumnCount(); c++) {
            tabela.getColumnModel().getColumn(c).setCellRenderer(celula);
            int largura = tabela.getTableHeader().getDefaultRenderer()
                    .getTableCellRendererComponent(tabela, tabela.getColumnName(c), false, false, -1, c)
                    .getPreferredSize().width;
            for (int l = 0; l < tabela.getRowCount(); l++) {
                largura = Math.max(largura,
                        tabela.prepareRenderer(tabela.getCellRenderer(l, c), l, c).getPreferredSize().width);
            }
            tabela.getColumnModel().getColumn(c).setPreferredWidth(largura + 28);
        }
        tabela.setPreferredScrollableViewportSize(
                new Dimension(Math.min(tabela.getPreferredSize().width, 820), tabela.getRowHeight() * 8));

        tabela.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "confirmar");
        tabela.getActionMap().put("confirmar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JButton padrao = tabela.getRootPane().getDefaultButton();
                if (padrao != null) {
                    padrao.doClick();
                }
            }
        });

        JTextField busca = new CampoTexto("", 26, "Buscar em todas as colunas");
        JLabel contagem = rotulo("", TEXTO_SUAVE, 0, false);
        Runnable filtrar = () -> {
            String texto = busca.getText().trim();
            if (texto.isEmpty()) {
                ordenador.setRowFilter(null);
            } else {
                ordenador.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(texto)));
            }
            contagem.setText(tabela.getRowCount() == modelo.getRowCount()
                    ? modelo.getRowCount() + " registro(s)"
                    : tabela.getRowCount() + " de " + modelo.getRowCount() + " registro(s)");
            if (selecionarPrimeira && tabela.getRowCount() > 0 && tabela.getSelectedRow() < 0) {
                tabela.setRowSelectionInterval(0, 0);
            }
        };
        busca.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrar.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrar.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrar.run();
            }
        });
        filtrar.run();

        JPanel ferramentas = new JPanel(new BorderLayout(12, 0));
        ferramentas.setOpaque(false);
        ferramentas.add(busca, BorderLayout.WEST);
        ferramentas.add(contagem, BorderLayout.EAST);

        JScrollPane rolagem = new JScrollPane(tabela);
        rolagem.setBorder(new LineBorder(BORDA));
        rolagem.getViewport().setBackground(CARTAO);

        JPanel painel = new JPanel(new BorderLayout(0, 14));
        painel.setOpaque(false);
        painel.add(ferramentas, BorderLayout.NORTH);
        painel.add(rolagem, BorderLayout.CENTER);
        return new Grade(tabela, painel);
    }

    static <T> void mostrarTabela(String titulo, String subtitulo, List<T> itens, String[] colunas,
                                  Function<T, Object[]> linha, String vazio) {
        if (itens.isEmpty()) {
            info(vazio);
            return;
        }
        Grade g = grade(colunas, itens.stream().map(linha).toList(), false);
        tela(titulo, subtitulo == null ? "Clique no cabeçalho de uma coluna para ordenar." : subtitulo,
                g.componente(), true, new String[]{"Fechar"});
    }

    static <T> T selecionar(String titulo, String mensagem, List<T> itens, String[] colunas,
                            Function<T, Object[]> linha, String vazio, String acao) {
        if (itens.isEmpty()) {
            info(vazio);
            return null;
        }
        Grade g = grade(colunas, itens.stream().map(linha).toList(), true);
        JTable tabela = g.tabela();
        int[] duplo = {-1};
        tabela.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int clicada = tabela.rowAtPoint(e.getPoint());
                if (e.getClickCount() == 2 && clicada >= 0) {
                    duplo[0] = tabela.convertRowIndexToModel(clicada);
                    responder(-1);
                }
            }
        });
        int botao = tela(titulo, mensagem + "\nSelecione uma linha e clique em " + acao + " (ou dê dois cliques).",
                g.componente(), true, new String[]{acao, "Voltar"});
        if (duplo[0] >= 0) {
            return itens.get(duplo[0]);
        }
        if (botao != 0 || tabela.getSelectedRow() < 0) {
            return null;
        }
        return itens.get(tabela.convertRowIndexToModel(tabela.getSelectedRow()));
    }

    static Object[] linhaCarro(Carro c) {
        return new Object[]{c.getModelo(), c.getMarca(), c.getAno(), c.getCor(), c.getPlaca(), c.getGrupo().name(),
                c.getEstado().name(), c.getQuilometragem(), c.getFilial() == null ? "-" : c.getFilial().getCnpj(),
                c.getChassi()};
    }

    static Object[] linhaEscolha(Carro c, String situacao) {
        return new Object[]{c.getModelo(), c.getMarca(), c.getAno(), c.getCor(), c.getPlaca(), c.getGrupo().name(),
                situacao};
    }

    static Object[] linhaReserva(ReservaDAO.Registro r) {
        return new Object[]{r.id(), r.status(), r.grupo(), valor(r.carroChassi()), Entrada.formatar(r.dataRetirada()),
                Entrada.formatar(r.dataDevolucao()), r.kmPrevistos(), Entrada.moeda(r.valor())};
    }

    static Object[] linhaContrato(ContratoDAO.Registro c) {
        return new Object[]{c.id(), c.reservaId(), c.ativo() ? "Ativo" : "Cancelado", c.nome(), c.cpf(),
                valor(c.cnpj()), c.carroChassi(), c.periodoDias(), Entrada.moeda(c.valor()), c.formaPagamento()};
    }

    static Object[] linhaNota(NfsDAO.Registro n) {
        return new Object[]{n.id(), n.reservaId(), Entrada.formatar(n.data()), n.cpf(), valor(n.cnpj()),
                Entrada.moeda(n.valor()), n.formaPagamento(), valor(n.banco())};
    }

    static Object[] linhaFilial(Filial f) {
        return new Object[]{f.getCnpj(), f.getEndereco(), f.isPrincipal() ? "Sim" : "Não",
                f.getGerente() == null ? "-" : f.getGerente().getNome() + " (CPF " + f.getGerente().getCpf() + ")",
                f.getCarros().size() + " de " + Filial.CAPACIDADE_MAXIMA_CARROS};
    }

    static Object[] linhaCliente(Cliente c) {
        var m = c.getMotorista();
        return new Object[]{c.getNome(), c.getCpf(), c.getId(), c.getEmail(), m.getNome(), m.getCnh(),
                Entrada.formatar(m.getDataValidadeCnh()), c.isBloqueado() ? "Bloqueado" : "Ativo"};
    }

    static Object[] linhaFuncionario(FuncionarioDAO.Registro f) {
        return new Object[]{f.nome(), f.cpf(), f.id(), f.email(), valor(f.cargo()), valor(f.filialCnpj()),
                Entrada.moeda(f.salario())};
    }

    static String descricao(Carro c) {
        return c.getModelo() + " (" + c.getMarca() + " " + c.getAno() + ", " + c.getCor() + ")"
                + " - placa " + c.getPlaca() + " - grupo " + c.getGrupo();
    }

    static String detalhes(ContratoDAO.Registro c) {
        return "Contrato nº " + c.id() + " (reserva " + c.reservaId() + ") - " + (c.ativo() ? "ATIVO" : "CANCELADO")
                + "\n  " + c.nome() + " - CPF " + c.cpf() + " | Filial " + valor(c.cnpj())
                + "\n  Carro " + c.carroChassi() + " | " + c.periodoDias() + " dia(s) | "
                + Entrada.moeda(c.valor()) + " | " + c.formaPagamento();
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
        JPanel conteudo = new JPanel(new GridBagLayout());
        conteudo.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.insets = new Insets(6, 0, 6, 0);
        conteudo.add(rotulo("Bem-vindo!", PRIMARIA_ESCURA, 14, true), g);
        conteudo.add(rotulo(html("Clique em Acessar para entrar ou em Sair para "
                + "encerrar o programa.", true), TEXTO_SUAVE, 1, false), g);

        return tela("Sistema de Reserva de Carros", null, conteudo, false, new String[]{"Acessar", "Sair"}) == 0;
    }

    static final int LOGIN = 0;
    static final int CADASTRAR = 1;
    static final int CANCELAR = 2;

    static String nomeUsuario = "";
    static String senhaUsuario = "";

    static JPanel formulario(String[] rotulos, JComponent[] campos) {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 8, 6, 8);
        for (int i = 0; i < rotulos.length; i++) {
            g.gridy = i;
            g.gridx = 0;
            g.anchor = GridBagConstraints.EAST;
            g.fill = GridBagConstraints.NONE;
            g.weightx = 0;
            JLabel rotulo = new JLabel(rotulos[i]);
            rotulo.setForeground(TEXTO);
            painel.add(rotulo, g);
            g.gridx = 1;
            g.anchor = GridBagConstraints.WEST;
            g.fill = GridBagConstraints.HORIZONTAL;
            g.weightx = 1;
            painel.add(campos[i], g);
        }
        return painel;
    }

    static int logar() {
        String[] opcoes = {"Entrar", "Cadastrar", "Voltar"};

        while (true) {
            JTextField campoNome = new CampoTexto("", 24, "Nome de usuário");
            JPasswordField campoSenha = new CampoSenha("", 24, "Senha");

            int escolha = tela("Entrar", "Use seu nome de usuário (ou CPF) e a sua senha.",
                    formulario(new String[]{"Usuário", "Senha"}, new JComponent[]{campoNome, campoSenha}),
                    false, opcoes);

            if (escolha < 0 || escolha == CANCELAR) {
                return CANCELAR;
            }

            if (escolha == LOGIN && campoNome.getText().trim().isEmpty()) {
                aviso("Campo obrigatório", "O campo usuário não pode ficar em branco.", "OptionPane.warningIcon",
                        new String[]{"OK"});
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
        return telaCampos(titulo, "Preencha os campos e clique em Salvar.", rotulos, opcoes, senha, iniciais);
    }

    static String[] telaCampos(String titulo, String subtitulo, String[] rotulos, String[][] opcoes, boolean[] senha,
                               String[] iniciais) {
        JComponent[] campos = new JComponent[rotulos.length];
        for (int i = 0; i < rotulos.length; i++) {
            String inicial = iniciais == null || iniciais[i] == null ? "" : iniciais[i];
            if (opcoes != null && opcoes[i] != null) {
                JComboBox<String> combo = new JComboBox<>(opcoes[i]);
                if (!inicial.isEmpty()) {
                    combo.setSelectedItem(inicial);
                }
                campos[i] = combo;
            } else if (senha != null && senha[i]) {
                campos[i] = new CampoSenha(inicial, 24, null);
            } else {
                campos[i] = new CampoTexto(inicial, 24, null);
            }
        }

        int escolha = tela(titulo, subtitulo, formulario(rotulos, campos), false, new String[]{"Salvar", "Cancelar"});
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

    static int escolherDaLista(String mensagem, String titulo, List<String> opcoes) {
        if (opcoes.isEmpty()) {
            return -1;
        }
        JComboBox<String> combo = new JComboBox<>(opcoes.toArray(new String[0]));
        combo.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXXXXXXXXXX");
        int r = caixa(titulo, mensagem, "OptionPane.questionIcon", combo, new String[]{"Confirmar", "Voltar"});
        return r == 0 ? combo.getSelectedIndex() : -1;
    }

    static String[] cnpjsDasFiliais(boolean comVazio) {
        List<String> lista = new ArrayList<>();
        if (comVazio) {
            lista.add("");
        }
        frota.listarFiliais().forEach(f -> lista.add(f.getCnpj()));
        return lista.toArray(new String[0]);
    }

    static JPanel painelDetalhes(String[][] linhas) {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        for (int i = 0; i < linhas.length; i++) {
            g.gridy = i;
            if (linhas[i].length == 1) {
                g.gridx = 0;
                g.gridwidth = 2;
                g.anchor = GridBagConstraints.WEST;
                g.insets = new Insets(i == 0 ? 0 : 18, 0, 8, 0);
                JLabel secao = rotulo(linhas[i][0], PRIMARIA_ESCURA, 2, true);
                secao.setHorizontalAlignment(SwingConstants.LEFT);
                painel.add(secao, g);
                continue;
            }
            g.gridwidth = 1;
            g.insets = new Insets(4, 0, 4, 24);
            g.gridx = 0;
            g.anchor = GridBagConstraints.EAST;
            painel.add(rotulo(linhas[i][0], TEXTO_SUAVE, 0, false), g);
            g.insets = new Insets(4, 0, 4, 0);
            g.gridx = 1;
            g.anchor = GridBagConstraints.WEST;
            JLabel conteudo = rotulo(valor(linhas[i][1]), TEXTO, 0, true);
            conteudo.setHorizontalAlignment(SwingConstants.LEFT);
            painel.add(conteudo, g);
        }
        return painel;
    }

    static void verPerfil() {
        Cliente c = usuarios.getClienteLogado();
        Funcionario f = usuarios.getFuncionarioLogado();
        String[][] linhas;
        if (c != null) {
            var m = c.getMotorista();
            linhas = new String[][]{
                    {"Dados pessoais"},
                    {"Nome", c.getNome()},
                    {"CPF", c.getCpf()},
                    {"Nome de usuário", c.getId()},
                    {"E-mail", c.getEmail()},
                    {"Cartão", c.getNumeroCartao()},
                    {"Situação", c.isBloqueado() ? "Bloqueado" : "Ativo"},
                    {"Motorista"},
                    {"Nome", m.getNome()},
                    {"CPF", m.getCpf()},
                    {"CNH", m.getCnh()},
                    {"Validade da CNH", Entrada.formatar(m.getDataValidadeCnh())}};
        } else if (f != null) {
            linhas = new String[][]{
                    {"Dados pessoais"},
                    {"Nome", f.getNome()},
                    {"CPF", f.getCpf()},
                    {"Nome de usuário", f.getId()},
                    {"E-mail", f.getEmail()},
                    {"Cartão", f.getNumeroCartao()},
                    {"Trabalho"},
                    {"Cargo", f.getCargo()}};
        } else {
            return;
        }
        if (tela("Meu perfil", "Seus dados cadastrados.", painelDetalhes(linhas), false,
                new String[]{"Editar perfil", "Voltar"}) == 0) {
            editarPerfil();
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
        int sair = opcoes.length - 1;
        int colunas = sair > 5 ? 2 : 1;

        GridLayout disposicao = new GridLayout(0, colunas, 14, 12);
        JPanel botoes = new JPanel(disposicao);
        botoes.setOpaque(false);
        for (int i = 0; i < sair; i++) {
            final int indice = i;
            JButton botao = botao(opcoes[i], false);
            botao.setFont(botao.getFont().deriveFont(botao.getFont().getSize2D() + 1));
            botao.setPreferredSize(new Dimension(300, botao.getPreferredSize().height + 14));
            botao.addActionListener(e -> {
                resultado[0] = indice;
                responder(-1);
            });
            botoes.add(botao);
        }
        JFrame j = janela();
        naTela(() -> {
            if (ajusteDoMenu != null) {
                j.removeComponentListener(ajusteDoMenu);
            }
            ajusteDoMenu = new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent ev) {
                    int desejadas = j.getWidth() < 760 ? 1 : colunas;
                    if (disposicao.getColumns() != desejadas) {
                        disposicao.setColumns(desejadas);
                        botoes.revalidate();
                    }
                }
            };
            j.addComponentListener(ajusteDoMenu);
            ajusteDoMenu.componentResized(null);
        });

        int r = tela(titulo, mensagem, botoes, false, new String[]{opcoes[sair]}, false);
        return r == 0 ? sair : resultado[0];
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
            int escolha = menuVertical("Menu do cliente", null, opcoes);

            if (escolha < 0 || escolha == LOGOFF) {
                usuarios.logoff();
                return;
            }
            String cpf = cliente.getCpf();
            switch (escolha) {
                case 0 -> fluxoReserva();
                case 1, 2, 3 -> verCarros(Carro.Grupo.values()[escolha - 1]);
                case 4 -> mostrarTabela("Minhas reservas", null, reservas.reservasDoCliente(cpf), COLUNAS_RESERVA,
                        Reserva::linhaReserva, "Você ainda não tem reservas.");
                case 5 -> mostrarTabela("Meus contratos", null, reservas.contratosDoCliente(cpf), COLUNAS_CONTRATO,
                        Reserva::linhaContrato, "Você ainda não tem contratos.");
                case 6 -> mostrarTabela("Minhas notas fiscais", null, reservas.notasDoCliente(cpf), COLUNAS_NOTA,
                        Reserva::linhaNota, "Você ainda não tem notas fiscais.");
                case 7 -> verPerfil();
                case 8 -> editarPerfil();
                default -> { }
            }
        }
    }

    static void verCarros(Carro.Grupo grupo) {
        String diaria = Entrada.moeda(reservas.tarifaDiaria(grupo.name()));
        mostrarTabela("Carros do grupo " + grupo, "Diária: " + diaria, frota.listarCarros(grupo), COLUNAS_CARRO,
                Reserva::linhaCarro, "Nenhum carro cadastrado no grupo " + grupo + ".");
    }

    static void menuFuncionario() {
        String[] opcoes = {
                "Modificar carros",
                "Modificar contratos",
                "Modificar filial",
                "Modificar cliente",
                "Modificar funcionário",
                "Registrar devolução",
                "Ver meu perfil",
                "Editar meu perfil",
                "Logoff"
        };
        while (true) {
            int escolha = menuVertical("Área do funcionário", null, opcoes);

            switch (escolha) {
                case 0 -> menuModificar("carro");
                case 1 -> menuModificar("contrato");
                case 2 -> menuModificar("filial");
                case 3 -> menuModificar("cliente");
                case 4 -> menuModificar("funcionário");
                case 5 -> registrarDevolucao();
                case 6 -> verPerfil();
                case 7 -> editarPerfil();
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
            int escolha = menuVertical(titulo, null, opcoes);

            if (escolha < 0 || escolha == opcoes.length - 1) {
                return;
            }
            switch (entidade) {
                case "carro" -> acaoCarro(escolha);
                case "contrato" -> acaoContrato(escolha + 1);
                case "filial" -> acaoFilial(escolha);
                case "cliente" -> acaoCliente(escolha);
                case "funcionário" -> acaoFuncionario(escolha);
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

    static Carro selecionarCarro(String titulo, String acao) {
        return selecionar(titulo, "Carros cadastrados.", frota.listarCarros(), COLUNAS_CARRO, Reserva::linhaCarro,
                "Nenhum carro cadastrado.", acao);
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
                Carro c = selecionarCarro("Remover carro", "Remover");
                if (c != null && confirmar("Remover " + descricao(c) + "?", "Remover carro")
                        && executar(() -> frota.removerCarro(c.getChassi()))) {
                    info("Carro removido.");
                }
            }
            case EDITAR -> {
                Carro c = selecionarCarro("Editar carro", "Editar");
                if (c == null) {
                    return;
                }
                DadosCarro d = formularioCarro("Editando carro", c);
                if (d != null && executar(() -> reservas.editarCarro(c.getChassi(), d))) {
                    info("Dados do carro atualizados.");
                }
            }
            case VER -> mostrarTabela("Carros", null, frota.listarCarros(), COLUNAS_CARRO, Reserva::linhaCarro,
                    "Nenhum carro cadastrado.");
            default -> { }
        }
    }

    static ContratoDAO.Registro selecionarContrato(String titulo, String acao) {
        return selecionar(titulo, "Contratos registrados.", reservas.listarContratos(), COLUNAS_CONTRATO,
                Reserva::linhaContrato, "Nenhum contrato registrado.", acao);
    }

    static void acaoContrato(int acao) {
        switch (acao) {
            case REMOVER -> {
                ContratoDAO.Registro c = selecionarContrato("Cancelar contrato", "Cancelar contrato");
                if (c != null && confirmar(detalhes(c) + "\n\nCancelar este contrato?", "Cancelar contrato")
                        && executar(() -> reservas.definirContratoAtivo(String.valueOf(c.id()), false))) {
                    info("Contrato cancelado.");
                }
            }
            case EDITAR -> {
                ContratoDAO.Registro c = selecionarContrato("Editar contrato", "Editar");
                if (c == null) {
                    return;
                }
                String[] rotulos = {"Contrato", "Ativo"};
                String[][] opcoes = {null, {"Sim", "Não"}};
                String[] v = telaCampos("Editando contrato nº " + c.id(), rotulos, opcoes, null,
                        new String[]{detalhes(c).lines().findFirst().orElse(""), c.ativo() ? "Sim" : "Não"});
                if (v != null && executar(() -> reservas.definirContratoAtivo(String.valueOf(c.id()),
                        "Sim".equals(v[1])))) {
                    info("Contrato atualizado.");
                }
            }
            case VER -> mostrarTabela("Contratos", null, reservas.listarContratos(), COLUNAS_CONTRATO,
                    Reserva::linhaContrato, "Nenhum contrato registrado.");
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

    static Filial selecionarFilial(String titulo, String acao) {
        return selecionar(titulo, "Filiais cadastradas.", frota.listarFiliais(), COLUNAS_FILIAL,
                Reserva::linhaFilial, "Nenhuma filial cadastrada.", acao);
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
                Filial f = selecionarFilial("Remover filial", "Remover");
                if (f != null && confirmar("Remover a filial " + f.getCnpj() + "?", "Remover filial")
                        && executar(() -> frota.removerFilial(f.getCnpj()))) {
                    info("Filial removida.");
                }
            }
            case EDITAR -> {
                Filial f = selecionarFilial("Editar filial", "Editar");
                if (f == null) {
                    return;
                }
                DadosFilial d = formularioFilial("Editando filial", f);
                if (d != null && executar(() -> frota.editarFilial(f.getCnpj(), d))) {
                    info("Dados da filial atualizados.");
                }
            }
            case VER -> mostrarTabela("Filiais", null, frota.listarFiliais(), COLUNAS_FILIAL, Reserva::linhaFilial,
                    "Nenhuma filial cadastrada.");
            default -> { }
        }
    }

    static Cliente selecionarCliente(String titulo, String acao) {
        return selecionar(titulo, "Clientes cadastrados.", usuarios.listarClientes(), COLUNAS_CLIENTE,
                Reserva::linhaCliente, "Nenhum cliente cadastrado.", acao);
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
                Cliente c = selecionarCliente("Remover cliente", "Remover");
                if (c != null && confirmar("Remover o cliente " + c.getNome() + "?", "Remover cliente")
                        && executar(() -> usuarios.removerCliente(c.getCpf()))) {
                    info("Cliente removido.");
                }
            }
            case EDITAR -> {
                Cliente c = selecionarCliente("Editar cliente", "Editar");
                if (c == null) {
                    return;
                }
                DadosCliente d = formularioCliente("Editando cliente " + c.getNome(), c, null);
                if (d != null && executar(() -> usuarios.editarCliente(c.getCpf(), d))) {
                    info("Dados do cliente " + c.getNome() + " atualizados.");
                }
            }
            case VER -> mostrarTabela("Clientes", null, usuarios.listarClientes(), COLUNAS_CLIENTE,
                    Reserva::linhaCliente, "Nenhum cliente cadastrado.");
            default -> { }
        }
    }

    static DadosFuncionario formularioFuncionario(String titulo, FuncionarioDAO.Registro atual) {
        String[] rotulos = {"CPF (11 dígitos, sem espaços)", "Nome", "Número do cartão", "ID (login)",
                atual == null ? "Senha" : "Nova senha (opcional)", "E-mail", "Cargo", "Endereço", "Salário (R$)",
                "Filial (CNPJ)"};
        boolean[] senha = new boolean[rotulos.length];
        senha[4] = true;
        String[][] opcoes = new String[rotulos.length][];
        opcoes[9] = cnpjsDasFiliais(true);

        String[] iniciais = atual == null ? null : new String[]{
                atual.cpf(), atual.nome(), atual.numeroCartao(), atual.id(), "", atual.email(), atual.cargo(),
                atual.endereco(), String.valueOf(atual.salario()), atual.filialCnpj()};

        String[] v = telaCampos(titulo, rotulos, opcoes, senha, iniciais);
        if (v == null) {
            return null;
        }
        DadosFuncionario d = new DadosFuncionario();
        d.cpf = v[0];
        d.nome = v[1];
        d.numeroCartao = v[2];
        d.id = v[3];
        d.senha = v[4];
        d.email = v[5];
        d.cargo = v[6];
        d.endereco = v[7];
        d.salario = v[8];
        d.filialCnpj = v[9];
        return d;
    }

    static FuncionarioDAO.Registro selecionarFuncionario(String titulo, String acao) {
        return selecionar(titulo, "Funcionários cadastrados.", usuarios.listarFuncionarios(), COLUNAS_FUNCIONARIO,
                Reserva::linhaFuncionario, "Nenhum funcionário cadastrado.", acao);
    }

    static void acaoFuncionario(int acao) {
        switch (acao) {
            case ADICIONAR -> {
                DadosFuncionario d = formularioFuncionario("Adicionar funcionário", null);
                if (d != null && executar(() -> usuarios.adicionarFuncionario(d))) {
                    info("Funcionário adicionado.\nO login é o ID \"" + d.id.trim() + "\" (ou o CPF).");
                }
            }
            case REMOVER -> {
                FuncionarioDAO.Registro f = selecionarFuncionario("Remover funcionário", "Remover");
                if (f != null && confirmar("Remover o funcionário " + f.nome() + "?", "Remover funcionário")
                        && executar(() -> usuarios.removerFuncionario(f.cpf()))) {
                    info("Funcionário removido.");
                }
            }
            case EDITAR -> {
                FuncionarioDAO.Registro f = selecionarFuncionario("Editar funcionário", "Editar");
                if (f == null) {
                    return;
                }
                DadosFuncionario d = formularioFuncionario("Editando funcionário " + f.nome(), f);
                if (d != null && executar(() -> usuarios.editarFuncionario(f.cpf(), d))) {
                    info("Dados do funcionário " + f.nome() + " atualizados.");
                }
            }
            case VER -> mostrarTabela("Funcionários", null, usuarios.listarFuncionarios(), COLUNAS_FUNCIONARIO,
                    Reserva::linhaFuncionario, "Nenhum funcionário cadastrado.");
            default -> { }
        }
    }

    static void registrarDevolucao() {
        ReservaDAO.Registro r = selecionar("Registrar devolução", "Reservas em execução.",
                reservas.reservasParaDevolucao(), COLUNAS_RESERVA, Reserva::linhaReserva,
                "Não há reservas em execução para devolver nesta sessão.", "Continuar");
        if (r == null) {
            return;
        }
        String id = String.valueOf(r.id());

        String[] rotulos = {"Km rodados", "Filial de devolução (CNPJ)", "Taxa local (R$)",
                "Taxa de outra filial (R$)"};
        String[][] opcoes = {null, cnpjsDasFiliais(false), null, null};
        String[] v = telaCampos("Devolução da reserva nº " + id, "Informe os dados da devolução.", rotulos, opcoes,
                null, new String[]{"", "", "0", "0"});
        if (v == null) {
            return;
        }
        ReservaController.DevolucaoConcluida d =
                tentar(() -> reservas.registrarDevolucao(id, v[0], v[1], v[2], v[3]));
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
        List<String> tarifas = new ArrayList<>();
        for (Carro.Grupo g : Carro.Grupo.values()) {
            tarifas.add(g + " = " + Entrada.moeda(reservas.tarifaDiaria(g.name())));
        }
        String subtitulo = "Diárias: " + String.join("   |   ", tarifas);

        String[] iniciais = {"A", Entrada.formatar(LocalDate.now()), Entrada.formatar(LocalDate.now().plusDays(3)),
                "300"};
        while (true) {
            String[] v = telaCampos("Iniciar reserva", subtitulo, rotulos, opcoes, null, iniciais);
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
        Carro.Grupo grupo = reservas.getGrupoEmAndamento();
        List<Carro> doGrupo = frota.listarCarros(grupo);
        if (doGrupo.isEmpty()) {
            return mostrarCarrosSimilares(null);
        }
        Carro c = selecionar("Escolher carro", "Qual carro do grupo " + grupo + " deseja reservar?", doGrupo,
                COLUNAS_ESCOLHA,
                x -> linhaEscolha(x, carroDisponivel(x.getChassi()) ? "Disponível" : "Indisponível"),
                "Nenhum carro no grupo " + grupo + ".", "Reservar");
        if (c == null) {
            return null;
        }
        if (!carroDisponivel(c.getChassi())) {
            return mostrarCarrosSimilares(c.getChassi());
        }
        return c.getChassi();
    }

    static String mostrarCarrosSimilares(String chassi) {
        List<Carro> alternativas = chassi == null ? reservas.carrosDisponiveis() : reservas.alternativas(chassi);
        if (alternativas.isEmpty()) {
            erro("O carro escolhido está indisponível e não há carros similares livres no período.");
            return null;
        }
        Carro.Grupo pedido = reservas.getGrupoEmAndamento();
        Carro c = selecionar("Carros similares", "O carro escolhido está indisponível.\nCarros similares disponíveis:",
                alternativas, COLUNAS_ESCOLHA,
                x -> linhaEscolha(x, x.getGrupo() != pedido ? "Upgrade, mesma tarifa" : "Disponível"),
                "", "Reservar");
        return c == null ? null : c.getChassi();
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
        aparencia();
        Conexao conexao;
        try {
            conexao = new Conexao();
        } catch (RuntimeException e) {
            erro("Não foi possível abrir o banco de dados:\n" + mensagemDe(e));
            encerrar();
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
        encerrar();
    }
}
