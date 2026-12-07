package controller;

import java.time.LocalDate;

final class Fixtures {
    static final String CHASSI_ONIX = "9BWZZZ377VT004251";
    static final String CHASSI_COROLLA = "9BWZZZ377VT004253";
    static final String FILIAL_PRINCIPAL = "11.111.111/0001-11";
    static final String FILIAL_BARRA = "22.222.222/0001-22";

    private Fixtures() {
    }

    static DadosCliente cliente(String cpf, String id) {
        DadosCliente d = new DadosCliente();
        d.cpf = cpf;
        d.nome = "Cliente " + id;
        d.numeroCartao = "4111111111111111";
        d.id = id;
        d.senha = "123";
        d.email = id + "@email.com";
        d.motoristaCnh = "CNH-" + cpf;
        d.motoristaNascimento = "10/05/1990";
        d.motoristaEmissaoCnh = "01/02/2010";
        d.motoristaValidadeCnh = Entrada.formatar(LocalDate.now().plusYears(5));
        return d;
    }

    static String hoje() {
        return Entrada.formatar(LocalDate.now());
    }

    static String daquiA(int dias) {
        return Entrada.formatar(LocalDate.now().plusDays(dias));
    }
}
