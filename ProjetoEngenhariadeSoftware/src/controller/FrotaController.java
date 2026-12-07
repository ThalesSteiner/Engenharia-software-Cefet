package controller;

import static controller.Entrada.enumValor;
import static controller.Entrada.inteiro;
import static controller.Entrada.obrigatorio;
import static controller.Entrada.primeiro;
import static controller.Entrada.texto;

import dao.CarroDAO;
import dao.Conexao;
import dao.FilialDAO;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Carro;
import model.Filial;
import model.Funcionario;

public class FrotaController {
    private final CarroDAO carroDAO;
    private final FilialDAO filialDAO;

    private final Map<String, Filial> filiais = new LinkedHashMap<>();
    private final Map<String, Carro> carros = new LinkedHashMap<>();

    public FrotaController(Conexao conexao) {
        this.carroDAO = new CarroDAO(conexao);
        this.filialDAO = new FilialDAO(conexao);
        recarregar();
    }

    public final void recarregar() {
        filiais.clear();
        carros.clear();
        for (Filial f : filialDAO.listar()) {
            filiais.put(f.getCnpj(), f);
        }
        for (CarroDAO.Linha linha : carroDAO.listar()) {
            carros.put(linha.chassi(), linha.paraModel(filiais));
        }
    }

    public List<Carro> listarCarros() {
        return new ArrayList<>(carros.values());
    }

    public List<Carro> listarCarros(Carro.Grupo grupo) {
        return carros.values().stream().filter(c -> c.getGrupo() == grupo).toList();
    }

    public Carro buscarCarro(String chassi) {
        Carro c = carros.get(obrigatorio(chassi, "Chassi"));
        if (c == null) {
            throw new IllegalArgumentException("Carro com chassi " + chassi.trim() + " não encontrado.");
        }
        return c;
    }

    public Carro adicionarCarro(DadosCarro d) {
        String chassi = Entrada.codigoAlfanumerico(d.chassi, "Chassi", 17);
        String placa = Entrada.codigoAlfanumerico(d.placa, "Placa", 7);
        if (carros.containsKey(chassi)) {
            throw new IllegalArgumentException("Já existe um carro com o chassi " + chassi + ".");
        }
        int km = Entrada.vazio(d.quilometragem) ? 0 : inteiro(d.quilometragem, "Quilometragem");
        Carro carro = new Carro(chassi, placa, texto(d.cor),
                obrigatorio(d.modelo, "Modelo"), inteiro(d.ano, "Ano"), texto(d.marca),
                Entrada.grupo(d.grupo), km, km, LocalDate.now());
        Filial filial = buscarFilial(d.filialCnpj);
        filial.adicionarCarros(carro);
        try {
            aplicarEstado(carro, enumValor(Carro.Estado.class, d.estado, "Estado"));
            carroDAO.inserir(carro, km, LocalDate.now());
        } catch (RuntimeException e) {
            filial.removerCarro(carro);
            throw e;
        }
        carros.put(chassi, carro);
        return carro;
    }

    public Carro editarCarro(String chassi, DadosCarro d) {
        Carro atual = buscarCarro(chassi);
        if (texto(d.chassi) != null && !texto(d.chassi).equals(atual.getChassi())) {
            throw new IllegalArgumentException("O chassi não pode ser alterado.");
        }
        CarroDAO.Linha salvo = carroDAO.buscar(atual.getChassi());
        int km = Entrada.vazio(d.quilometragem) ? atual.getQuilometragem()
                : inteiro(d.quilometragem, "Quilometragem");
        if (km < atual.getQuilometragem()) {
            throw new IllegalArgumentException("A quilometragem não pode diminuir.");
        }
        Carro.Estado estado = enumValor(Carro.Estado.class, d.estado, "Estado");
        if (estado == Carro.Estado.EM_MANUTENCAO && atual.getEstado() == Carro.Estado.ALUGADO) {
            throw new IllegalStateException("O carro está alugado e não pode ser colocado em manutenção.");
        }
        String placa = Entrada.vazio(d.placa) ? atual.getPlaca()
                : Entrada.codigoAlfanumerico(d.placa, "Placa", 7);
        Carro novo = new Carro(atual.getChassi(),
                placa,
                primeiro(d.cor, atual.getCor()),
                primeiro(d.modelo, atual.getModelo()),
                Entrada.vazio(d.ano) ? atual.getAno() : inteiro(d.ano, "Ano"),
                primeiro(d.marca, atual.getMarca()),
                Entrada.vazio(d.grupo) ? atual.getGrupo() : Entrada.grupo(d.grupo),
                km, salvo.kmUltimaRevisao(), salvo.dataUltimaRevisao());
        Filial destino = Entrada.vazio(d.filialCnpj) ? atual.getFilial() : buscarFilial(d.filialCnpj);
        aplicarEstado(novo, estado);

        Filial origem = atual.getFilial();
        if (origem != null) {
            origem.removerCarro(atual);
        }
        try {
            if (destino != null) {
                destino.adicionarCarros(novo);
            }
            carroDAO.atualizar(atual.getChassi(), novo);
        } catch (RuntimeException e) {
            if (destino != null) {
                destino.removerCarro(novo);
            }
            if (origem != null) {
                origem.adicionarCarros(atual);
            }
            throw e;
        }
        carros.put(novo.getChassi(), novo);
        return novo;
    }

    public void removerCarro(String chassi) {
        Carro carro = buscarCarro(chassi);
        if (carro.getEstado() == Carro.Estado.ALUGADO) {
            throw new IllegalStateException("Não é possível remover um carro alugado.");
        }
        carroDAO.remover(carro.getChassi());
        if (carro.getFilial() != null) {
            carro.getFilial().removerCarro(carro);
        }
        carros.remove(carro.getChassi());
    }

    void salvarSituacao(Carro carro) {
        carroDAO.atualizarSituacao(carro);
    }

    private static void aplicarEstado(Carro carro, Carro.Estado estado) {
        if (estado == Carro.Estado.ALUGADO) {
            carro.atualizarPreparacao(true, true);
        }
        carro.setEstado(estado);
    }

    public List<Filial> listarFiliais() {
        return new ArrayList<>(filiais.values());
    }

    public Filial buscarFilial(String cnpj) {
        Filial f = filiais.get(obrigatorio(cnpj, "CNPJ da filial"));
        if (f == null) {
            throw new IllegalArgumentException("Filial com CNPJ " + cnpj.trim() + " não encontrada.");
        }
        return f;
    }

    public Filial adicionarFilial(DadosFilial d) {
        String cnpj = Entrada.digitos(d.cnpj, "CNPJ", 14);
        Filial filial = new Filial(cnpj, obrigatorio(d.endereco, "Endereço"),
                gerente(d.gerenteCpf, d.gerenteNome, null));
        List<Filial> rede = new ArrayList<>(filiais.values());
        filial.cadastrar(rede);
        if (sim(d.principal)) {
            filial.definirPrincipal(rede);
        }
        filialDAO.inserir(filial);
        filiais.put(cnpj, filial);
        return filial;
    }

    public Filial editarFilial(String cnpj, DadosFilial d) {
        Filial atual = buscarFilial(cnpj);
        if (texto(d.cnpj) != null && !texto(d.cnpj).equals(atual.getCnpj())) {
            throw new IllegalArgumentException("O CNPJ não pode ser alterado.");
        }
        Funcionario gerenteAtual = atual.getGerente();
        Funcionario gerente = gerente(
                primeiro(d.gerenteCpf, gerenteAtual == null ? null : gerenteAtual.getCpf()),
                primeiro(d.gerenteNome, gerenteAtual == null ? null : gerenteAtual.getNome()),
                gerenteAtual == null ? null : gerenteAtual.getCpf());
        Filial nova = new Filial(atual.getCnpj(), primeiro(d.endereco, atual.getEndereco()), gerente);

        boolean principal = Entrada.vazio(d.principal) ? atual.isPrincipal() : sim(d.principal);
        List<Filial> rede = new ArrayList<>(filiais.values());
        rede.remove(atual);
        rede.add(nova);
        if (principal) {
            nova.definirPrincipal(rede);
        }
        filialDAO.atualizar(atual.getCnpj(), nova);

        List<Carro> daFilial = atual.getCarros();
        if (!daFilial.isEmpty()) {
            nova.adicionarCarros(daFilial.toArray(new Carro[0]));
        }
        filiais.put(nova.getCnpj(), nova);
        return nova;
    }

    public void removerFilial(String cnpj) {
        Filial filial = buscarFilial(cnpj);
        if (!filial.getCarros().isEmpty()) {
            throw new IllegalStateException("A filial ainda possui " + filial.getCarros().size()
                    + " carro(s). Transfira ou remova os carros antes.");
        }
        filialDAO.remover(filial.getCnpj());
        filiais.remove(filial.getCnpj());
    }

    private static Funcionario gerente(String cpf, String nome, String cpfExistente) {
        String c = texto(cpf);
        if (c == null) {
            return null;
        }
        if (!c.equals(cpfExistente)) {
            c = Entrada.digitos(cpf, "CPF do gerente", 11);
        }
        String n = primeiro(nome, "");
        return new Funcionario(c, n, null, c, "", "", "Gerente", null, 0);
    }

    private static boolean sim(String valor) {
        return valor != null && valor.trim().toLowerCase().startsWith("s");
    }
}
