package br.edu.unicap.estoquesenior.service;

import br.edu.unicap.estoquesenior.dto.HistoricoResponseDTO;
import br.edu.unicap.estoquesenior.model.EntradaMercadoria;
import br.edu.unicap.estoquesenior.model.ItemVenda;
import br.edu.unicap.estoquesenior.model.Produto;
import br.edu.unicap.estoquesenior.model.Venda;
import br.edu.unicap.estoquesenior.repository.EntradaMercadoriaRepository;
import br.edu.unicap.estoquesenior.repository.VendaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoricoServiceTest {

    @Mock
    private VendaRepository vendaRepository;

    @Mock
    private EntradaMercadoriaRepository entradaMercadoriaRepository;

    @InjectMocks
    private HistoricoService historicoService;

    @Test
    void deveConverterEOrdenarEntradasEVendasDaMaisRecenteParaMaisAntiga() {

        Produto produto = new Produto();
        produto.setId(7L);
        produto.setNome("Fralda Geriatrica");

        EntradaMercadoria entrada = new EntradaMercadoria();
        entrada.setId(10L);
        entrada.setProduto(produto);
        entrada.setQuantidade(4);
        entrada.setCustoUnitario(new BigDecimal("12.50"));
        entrada.setDataHora(
                LocalDateTime.of(2026, 10, 17, 9, 0)
        );

        Venda venda = new Venda();
        venda.setId(20L);
        venda.setDataHora(
                LocalDateTime.of(2026, 10, 18, 10, 0)
        );

        ItemVenda item = new ItemVenda();
        item.setProduto(produto);
        item.setQuantidade(2);
        item.setValorUnitario(new BigDecimal("20.00"));

        venda.getItens().add(item);

        when(
                entradaMercadoriaRepository.findAll()
        ).thenReturn(List.of(entrada));

        when(
                vendaRepository.findAll()
        ).thenReturn(List.of(venda));

        List<HistoricoResponseDTO> resultado =
                historicoService.listar();

        assertEquals(2, resultado.size());

        HistoricoResponseDTO saida = resultado.get(0);

        assertEquals("SAIDA", saida.tipo());
        assertEquals("VENDA", saida.origem());
        assertEquals(20L, saida.origemId());
        assertEquals(7L, saida.produtoId());
        assertEquals(
                "Fralda Geriatrica",
                saida.nomeProduto()
        );
        assertEquals(2, saida.quantidade());
        assertEquals(
                new BigDecimal("20.00"),
                saida.valorUnitario()
        );
        assertEquals(
                venda.getDataHora(),
                saida.dataHora()
        );

        HistoricoResponseDTO entradaResultado =
                resultado.get(1);

        assertEquals(
                "ENTRADA",
                entradaResultado.tipo()
        );
        assertEquals(
                "ENTRADA_MERCADORIA",
                entradaResultado.origem()
        );
        assertEquals(
                10L,
                entradaResultado.origemId()
        );
        assertEquals(
                4,
                entradaResultado.quantidade()
        );
        assertEquals(
                new BigDecimal("12.50"),
                entradaResultado.valorUnitario()
        );
        assertEquals(
                entrada.getDataHora(),
                entradaResultado.dataHora()
        );

        verify(
                entradaMercadoriaRepository
        ).findAll();

        verify(
                vendaRepository
        ).findAll();
    }

    @Test
    void deveUsarMesmoIdDeOrigemParaItensDaMesmaVenda() {

        Produto primeiroProduto = new Produto();
        primeiroProduto.setId(1L);
        primeiroProduto.setNome("Arroz");

        Produto segundoProduto = new Produto();
        segundoProduto.setId(2L);
        segundoProduto.setNome("Feijao");

        ItemVenda primeiroItem = new ItemVenda();
        primeiroItem.setProduto(primeiroProduto);
        primeiroItem.setQuantidade(1);
        primeiroItem.setValorUnitario(
                new BigDecimal("10.00")
        );

        ItemVenda segundoItem = new ItemVenda();
        segundoItem.setProduto(segundoProduto);
        segundoItem.setQuantidade(2);
        segundoItem.setValorUnitario(
                new BigDecimal("8.00")
        );

        Venda venda = new Venda();
        venda.setId(50L);
        venda.setDataHora(LocalDateTime.now());
        venda.getItens().add(primeiroItem);
        venda.getItens().add(segundoItem);

        when(
                entradaMercadoriaRepository.findAll()
        ).thenReturn(List.of());

        when(
                vendaRepository.findAll()
        ).thenReturn(List.of(venda));

        List<HistoricoResponseDTO> resultado =
                historicoService.listar();

        assertEquals(2, resultado.size());

        assertEquals(
                "VENDA",
                resultado.get(0).origem()
        );
        assertEquals(
                50L,
                resultado.get(0).origemId()
        );

        assertEquals(
                "VENDA",
                resultado.get(1).origem()
        );
        assertEquals(
                50L,
                resultado.get(1).origemId()
        );
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoHouverMovimentacoes() {

        when(
                entradaMercadoriaRepository.findAll()
        ).thenReturn(List.of());

        when(
                vendaRepository.findAll()
        ).thenReturn(List.of());

        List<HistoricoResponseDTO> resultado =
                historicoService.listar();

        assertEquals(
                List.of(),
                resultado
        );
    }
}