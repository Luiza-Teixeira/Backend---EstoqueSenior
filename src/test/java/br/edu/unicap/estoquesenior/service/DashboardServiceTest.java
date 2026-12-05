package br.edu.unicap.estoquesenior.service;

import br.edu.unicap.estoquesenior.dto.DashboardResponseDTO;
import br.edu.unicap.estoquesenior.model.Produto;
import br.edu.unicap.estoquesenior.model.Venda;
import br.edu.unicap.estoquesenior.model.ItemVenda;
import br.edu.unicap.estoquesenior.repository.ProdutoRepository;
import br.edu.unicap.estoquesenior.repository.VendaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private VendaRepository vendaRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    @DisplayName("Deve calcular o resumo do dashboard corretamente para vendas do dia de hoje")
    void deveCalcularResumoComSucesso() {
        // Arrange
        Produto p1 = new Produto();
        p1.setQuantidadeEstoque(5);
        p1.setEstoqueMinimo(10); // Estoque baixo

        Produto p2 = new Produto();
        p2.setQuantidadeEstoque(20);
        p2.setEstoqueMinimo(10); // OK

        when(produtoRepository.count()).thenReturn(2L);
        when(produtoRepository.findAll()).thenReturn(List.of(p1, p2));

        Venda v1 = new Venda();
        v1.setDataHora(LocalDateTime.now());
        v1.getItens().add(item(2, "50.00"));

        when(vendaRepository.findAll()).thenReturn(List.of(v1));

        // Act
        DashboardResponseDTO dto = dashboardService.obterResumo();

        // Assert
        assertEquals(2L, dto.getTotalProdutosCadastrados());
        assertEquals(1L, dto.getQuantidadeProdutosEstoqueBaixo());
        assertEquals(1L, dto.getQuantidadeVendasDia());
        assertEquals(new BigDecimal("100.00"), dto.getValorTotalVendidoDia());
    }

    @Test
    @DisplayName("Não deve incluir vendas de outros dias no resumo de hoje")
    void naoDeveIncluirVendasDeOutrosDiasNoResumo() {
        // Arrange
        when(produtoRepository.count()).thenReturn(0L);
        when(produtoRepository.findAll()).thenReturn(List.of());

        // Venda de ontem
        Venda vendaOntem = new Venda();
        vendaOntem.setDataHora(LocalDateTime.now().minusDays(1));
        vendaOntem.getItens().add(item(5, "100.00"));

        // Venda de hoje
        Venda vendaHoje = new Venda();
        vendaHoje.setDataHora(LocalDateTime.now());
        vendaHoje.getItens().add(item(1, "30.00"));

        when(vendaRepository.findAll()).thenReturn(List.of(vendaOntem, vendaHoje));

        // Act
        DashboardResponseDTO dto = dashboardService.obterResumo();

        // Assert
        assertEquals(1L, dto.getQuantidadeVendasDia(), "Deveria contabilizar apenas 1 venda (a de hoje)");
        assertEquals(new BigDecimal("30.00"), dto.getValorTotalVendidoDia(), "Valor total do dia deve ignorar a venda de ontem");
    }

    private ItemVenda item(int quantidade, String valor) {
        ItemVenda item = new ItemVenda();
        item.setQuantidade(quantidade);
        item.setValorUnitario(new BigDecimal(valor));
        return item;
    }

    @Test
    void deveContarVendasENaoItens() {
        when(produtoRepository.count()).thenReturn(0L);
        when(produtoRepository.findAll()).thenReturn(List.of());
        LocalDateTime agora = LocalDateTime.now();
        Venda primeira = new Venda();
        primeira.setDataHora(agora);
        primeira.getItens().addAll(List.of(item(1, "25.90"), item(2, "8.90")));
        Venda segunda = new Venda();
        segunda.setDataHora(agora);
        segunda.getItens().add(item(2, "18.90"));
        when(vendaRepository.findAll()).thenReturn(List.of(primeira, segunda));

        DashboardResponseDTO dto = dashboardService.obterResumo();
        assertEquals(2L, dto.getQuantidadeVendasDia());
        assertEquals(new BigDecimal("81.50"), dto.getValorTotalVendidoDia());
    }

    @Test
    void deveRetornarZeroQuandoNaoHouverVendas() {
        when(produtoRepository.count()).thenReturn(0L);
        when(produtoRepository.findAll()).thenReturn(List.of());
        when(vendaRepository.findAll()).thenReturn(List.of());
        DashboardResponseDTO dto = dashboardService.obterResumo();
        assertEquals(0L, dto.getQuantidadeVendasDia());
        assertEquals(0, BigDecimal.ZERO.compareTo(dto.getValorTotalVendidoDia()));
    }

    @Test
    void deveContarEstoqueIgualAoMinimoEIgnorarVendaSemData() {
        Produto produto = new Produto();
        produto.setQuantidadeEstoque(5);
        produto.setEstoqueMinimo(5);
        when(produtoRepository.count()).thenReturn(1L);
        when(produtoRepository.findAll()).thenReturn(List.of(produto));
        Venda venda = new Venda();
        venda.getItens().add(item(1, "10.00"));
        when(vendaRepository.findAll()).thenReturn(List.of(venda));
        DashboardResponseDTO dto = dashboardService.obterResumo();
        assertEquals(1L, dto.getQuantidadeProdutosEstoqueBaixo());
        assertEquals(0L, dto.getQuantidadeVendasDia());
        assertEquals(0, BigDecimal.ZERO.compareTo(dto.getValorTotalVendidoDia()));
    }
}
