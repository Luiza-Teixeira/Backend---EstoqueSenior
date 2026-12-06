package br.edu.unicap.estoquesenior.service;

import br.edu.unicap.estoquesenior.exception.EstoqueInsuficienteException;
import br.edu.unicap.estoquesenior.exception.ProdutoNaoEncontradoException;
import br.edu.unicap.estoquesenior.exception.QuantidadeVendaInvalidaException;
import br.edu.unicap.estoquesenior.model.Produto;
import br.edu.unicap.estoquesenior.dto.ItemVendaRequestDTO;
import br.edu.unicap.estoquesenior.model.Venda;
import br.edu.unicap.estoquesenior.repository.ProdutoRepository;
import br.edu.unicap.estoquesenior.repository.VendaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VendaServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private VendaRepository vendaRepository;

    @InjectMocks
    private VendaService vendaService;

    private Produto produto;

    @BeforeEach
    void configurar() {
        produto = new Produto();
        produto.setId(1L);
        produto.setNome("Fralda Geriátrica");
        produto.setPrecoVenda(new BigDecimal("45.00"));
        produto.setQuantidadeEstoque(10);
        produto.setEstoqueMinimo(2);
    }

    @Test
    void deveRegistrarVendaComSucesso() {
        when(produtoRepository.buscarPorIdComBloqueio(1L)).thenReturn(Optional.of(produto));
        when(vendaRepository.save(any(Venda.class))).thenAnswer(invocacao -> {
            Venda venda = invocacao.getArgument(0);
            venda.setId(100L);
            return venda;
        });

        Venda venda = vendaService.registrarVenda(List.of(new ItemVendaRequestDTO(1L, 2)));

        assertNotNull(venda);
        assertEquals(100L, venda.getId());
        assertEquals(2, venda.getItens().getFirst().getQuantidade());
        assertEquals(new BigDecimal("45.00"), venda.getItens().getFirst().getValorUnitario());
        assertEquals(8, produto.getQuantidadeEstoque());
        assertNotNull(venda.getDataHora());

        verify(produtoRepository).save(produto);
        verify(vendaRepository).save(any(Venda.class));
    }

    @Test
    void naoDeveRegistrarVendaComEstoqueInsuficiente() {
        produto.setQuantidadeEstoque(3);
        when(produtoRepository.buscarPorIdComBloqueio(1L)).thenReturn(Optional.of(produto));

        EstoqueInsuficienteException erro = assertThrows(
                EstoqueInsuficienteException.class,
                () -> vendaService.registrarVenda(List.of(new ItemVendaRequestDTO(1L, 5)))
        );

        assertEquals("Estoque insuficiente para Fralda Geriátrica.", erro.getMessage());
        assertEquals(3, produto.getQuantidadeEstoque());

        verify(produtoRepository, never()).save(any(Produto.class));
        verify(vendaRepository, never()).save(any(Venda.class));
    }

    @Test
    void naoDeveRegistrarVendaComQuantidadeZero() {
        QuantidadeVendaInvalidaException erro = assertThrows(
                QuantidadeVendaInvalidaException.class,
                () -> vendaService.registrarVenda(List.of(new ItemVendaRequestDTO(1L, 0)))
        );

        assertEquals("Produto ou quantidade inválida.", erro.getMessage());
        verifyNoInteractions(produtoRepository, vendaRepository);
    }

    @Test
    void naoDeveRegistrarVendaComQuantidadeNegativa() {
        QuantidadeVendaInvalidaException erro = assertThrows(
                QuantidadeVendaInvalidaException.class,
                () -> vendaService.registrarVenda(List.of(new ItemVendaRequestDTO(1L, -1)))
        );

        assertEquals("Produto ou quantidade inválida.", erro.getMessage());
        verifyNoInteractions(produtoRepository, vendaRepository);
    }

    @Test
    void naoDeveRegistrarVendaDeProdutoInexistente() {
        when(produtoRepository.buscarPorIdComBloqueio(999L)).thenReturn(Optional.empty());

        ProdutoNaoEncontradoException erro = assertThrows(
                ProdutoNaoEncontradoException.class,
                () -> vendaService.registrarVenda(List.of(new ItemVendaRequestDTO(999L, 2)))
        );

        assertEquals("Produto não encontrado.", erro.getMessage());
        verify(produtoRepository).buscarPorIdComBloqueio(999L);
        verify(vendaRepository, never()).save(any(Venda.class));
    }

    @Test
    void deveListarTodasAsVendas() {
        Venda venda1 = new Venda();
        Venda venda2 = new Venda();
        when(vendaRepository.findAll()).thenReturn(List.of(venda1, venda2));

        List<Venda> resultado = vendaService.listar();

        assertEquals(2, resultado.size());
        verify(vendaRepository, times(1)).findAll();
    }

    @Test
    void deveBuscarVendaPorIdComSucesso() {
        Venda venda = new Venda();
        venda.setId(1L);
        when(vendaRepository.findById(1L)).thenReturn(Optional.of(venda));

        Optional<Venda> resultado = vendaService.buscarPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(1L, resultado.get().getId());
        verify(vendaRepository, times(1)).findById(1L);
    }

    @Test
    void deveRetornarVazioQuandoBuscarVendaPorIdInexistente() {
        when(vendaRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<Venda> resultado = vendaService.buscarPorId(99L);

        assertTrue(resultado.isEmpty());
        verify(vendaRepository, times(1)).findById(99L);
    }

    @Test
    void deveRegistrarUmaVendaComVariosProdutos() {
        Produto segundo = new Produto();
        segundo.setId(2L);
        segundo.setNome("Óleo");
        segundo.setPrecoVenda(new BigDecimal("8.90"));
        segundo.setQuantidadeEstoque(10);
        when(produtoRepository.buscarPorIdComBloqueio(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.buscarPorIdComBloqueio(2L)).thenReturn(Optional.of(segundo));
        when(vendaRepository.save(any(Venda.class))).thenAnswer(i -> i.getArgument(0));

        Venda venda = vendaService.registrarVenda(List.of(
                new ItemVendaRequestDTO(1L, 1), new ItemVendaRequestDTO(2L, 2)));

        assertEquals(2, venda.getItens().size());
        assertEquals(new BigDecimal("62.80"), venda.getValorTotal());
        assertEquals(9, produto.getQuantidadeEstoque());
        assertEquals(8, segundo.getQuantidadeEstoque());
        verify(vendaRepository, times(1)).save(venda);
        // O preço do produto pode mudar sem alterar o valor da venda.
        segundo.setPrecoVenda(new BigDecimal("99.00"));
        assertEquals(new BigDecimal("62.80"), venda.getValorTotal());
    }

    @Test
    void naoDeveAlterarNenhumEstoqueSeOutroItemForInvalido() {
        Produto segundo = new Produto();
        segundo.setId(2L);
        segundo.setNome("Óleo");
        segundo.setQuantidadeEstoque(1);
        when(produtoRepository.buscarPorIdComBloqueio(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.buscarPorIdComBloqueio(2L)).thenReturn(Optional.of(segundo));
        assertThrows(EstoqueInsuficienteException.class, () -> vendaService.registrarVenda(List.of(
                new ItemVendaRequestDTO(1L, 1), new ItemVendaRequestDTO(2L, 2))));
        assertEquals(10, produto.getQuantidadeEstoque());
        assertEquals(1, segundo.getQuantidadeEstoque());
        verify(produtoRepository, never()).save(any());
        verifyNoInteractions(vendaRepository);
    }

    @Test
    void deveSomarQuantidadesDeProdutosRepetidos() {
        when(produtoRepository.buscarPorIdComBloqueio(1L)).thenReturn(Optional.of(produto));
        when(vendaRepository.save(any(Venda.class))).thenAnswer(i -> i.getArgument(0));
        Venda venda = vendaService.registrarVenda(List.of(
                new ItemVendaRequestDTO(1L, 2), new ItemVendaRequestDTO(1L, 3)));
        assertEquals(1, venda.getItens().size());
        assertEquals(5, venda.getItens().getFirst().getQuantidade());
        assertEquals(5, produto.getQuantidadeEstoque());
    }

    @Test
    void naoDeveAceitarItensRepetidosAcimaDoEstoque() {
        when(produtoRepository.buscarPorIdComBloqueio(1L)).thenReturn(Optional.of(produto));
        assertThrows(EstoqueInsuficienteException.class, () -> vendaService.registrarVenda(List.of(
                new ItemVendaRequestDTO(1L, 6), new ItemVendaRequestDTO(1L, 5))));
        assertEquals(10, produto.getQuantidadeEstoque());
        verify(produtoRepository, never()).save(any());
        verifyNoInteractions(vendaRepository);
    }

    @Test
    void naoDeveRegistrarVendaVazia() {
        assertThrows(QuantidadeVendaInvalidaException.class, () -> vendaService.registrarVenda(List.of()));
        verifyNoInteractions(produtoRepository, vendaRepository);
    }
}
