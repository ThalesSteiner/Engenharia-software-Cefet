package controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dao.Conexao;
import java.nio.file.Path;
import model.Carro;
import model.Filial;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FrotaControllerTest {
    @TempDir
    Path pasta;

    private Conexao conexao;
    private FrotaController frota;

    @BeforeEach
    void abrirBanco() {
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        frota = new FrotaController(conexao);
    }

    @AfterEach
    void fecharBanco() {
        conexao.close();
    }

    private FrotaController reabrir() {
        conexao.close();
        conexao = new Conexao(pasta.resolve("teste.db").toString());
        return new FrotaController(conexao);
    }

    private static DadosCarro novoCarro(String chassi, String placa) {
        DadosCarro d = new DadosCarro();
        d.chassi = chassi;
        d.placa = placa;
        d.cor = "Azul";
        d.modelo = "Kwid";
        d.ano = "2024";
        d.marca = "Renault";
        d.grupo = "A";
        d.filialCnpj = Fixtures.FILIAL_PRINCIPAL;
        return d;
    }

    @Test
    void dadosIniciaisSaoCarregados() {
        assertEquals(6, frota.listarCarros().size());
        assertEquals(2, frota.listarFiliais().size());
        assertEquals(2, frota.listarCarros(Carro.Grupo.C).size());
        assertTrue(frota.buscarFilial(Fixtures.FILIAL_PRINCIPAL).isPrincipal());
        assertEquals(6, frota.buscarFilial(Fixtures.FILIAL_PRINCIPAL).getCarros().size());
    }

    @Test
    void adicionarCarroGravaNoBanco() {
        frota.adicionarCarro(novoCarro("CHASSI-NOVO", "XYZ9A99"));
        Carro salvo = reabrir().buscarCarro("CHASSI-NOVO");
        assertEquals("Kwid", salvo.getModelo());
        assertEquals(Carro.Estado.DISPONIVEL, salvo.getEstado());
        assertEquals(Fixtures.FILIAL_PRINCIPAL, salvo.getFilial().getCnpj());
    }

    @Test
    void carroPrecisaDeFilialExistenteEGrupoValido() {
        DadosCarro semFilial = novoCarro("CHASSI-NOVO", "XYZ9A99");
        semFilial.filialCnpj = "00.000.000/0000-00";
        assertThrows(IllegalArgumentException.class, () -> frota.adicionarCarro(semFilial));

        DadosCarro grupoInvalido = novoCarro("CHASSI-NOVO", "XYZ9A99");
        grupoInvalido.grupo = "Z";
        assertThrows(IllegalArgumentException.class, () -> frota.adicionarCarro(grupoInvalido));
        assertEquals(6, frota.listarCarros().size());
    }

    @Test
    void editarCarroMudaFilialEMantemCamposEmBranco() {
        DadosCarro alteracao = new DadosCarro();
        alteracao.cor = "Vermelho";
        alteracao.filialCnpj = Fixtures.FILIAL_BARRA;
        frota.editarCarro(Fixtures.CHASSI_ONIX, alteracao);

        FrotaController reaberta = reabrir();
        Carro salvo = reaberta.buscarCarro(Fixtures.CHASSI_ONIX);
        assertEquals("Vermelho", salvo.getCor());
        assertEquals("Onix", salvo.getModelo());
        assertEquals(Fixtures.FILIAL_BARRA, salvo.getFilial().getCnpj());
        assertEquals(5, reaberta.buscarFilial(Fixtures.FILIAL_PRINCIPAL).getCarros().size());
        assertEquals(1, reaberta.buscarFilial(Fixtures.FILIAL_BARRA).getCarros().size());
    }

    @Test
    void quilometragemNaoPodeDiminuir() {
        DadosCarro alteracao = new DadosCarro();
        alteracao.quilometragem = "500";
        frota.editarCarro(Fixtures.CHASSI_ONIX, alteracao);
        alteracao.quilometragem = "100";
        assertThrows(IllegalArgumentException.class, () -> frota.editarCarro(Fixtures.CHASSI_ONIX, alteracao));
    }

    @Test
    void removerCarro() {
        frota.removerCarro(Fixtures.CHASSI_ONIX);
        FrotaController reaberta = reabrir();
        assertEquals(5, reaberta.listarCarros().size());
        assertThrows(IllegalArgumentException.class, () -> reaberta.buscarCarro(Fixtures.CHASSI_ONIX));
    }

    @Test
    void novaFilialPrincipalDesmarcaAAnterior() {
        DadosFilial d = new DadosFilial();
        d.cnpj = "33.333.333/0001-33";
        d.endereco = "Rua Nova, 10";
        d.principal = "Sim";
        d.gerenteCpf = "123";
        d.gerenteNome = "Ana";
        frota.adicionarFilial(d);

        FrotaController reaberta = reabrir();
        assertTrue(reaberta.buscarFilial("33.333.333/0001-33").isPrincipal());
        assertEquals(1, reaberta.listarFiliais().stream().filter(Filial::isPrincipal).count());
        assertEquals("Ana", reaberta.buscarFilial("33.333.333/0001-33").getGerente().getNome());
    }

    @Test
    void naoRemoveFilialComCarros() {
        assertThrows(IllegalStateException.class, () -> frota.removerFilial(Fixtures.FILIAL_PRINCIPAL));
        frota.removerFilial(Fixtures.FILIAL_BARRA);
        assertEquals(1, reabrir().listarFiliais().size());
    }

    @Test
    void editarFilialMantemOsCarros() {
        DadosFilial d = new DadosFilial();
        d.endereco = "Endereço novo";
        Filial editada = frota.editarFilial(Fixtures.FILIAL_PRINCIPAL, d);
        assertEquals(6, editada.getCarros().size());
        assertEquals(editada, frota.buscarCarro(Fixtures.CHASSI_ONIX).getFilial());
        assertEquals("Endereço novo", reabrir().buscarFilial(Fixtures.FILIAL_PRINCIPAL).getEndereco());
    }
}
