package br.edu.unicap.estoquesenior.service;

import br.edu.unicap.estoquesenior.dto.ItemVendaRequestDTO;
import br.edu.unicap.estoquesenior.dto.VendaRequestDTO;
import br.edu.unicap.estoquesenior.exception.EstoqueInsuficienteException;
import br.edu.unicap.estoquesenior.exception.ProdutoNaoEncontradoException;
import br.edu.unicap.estoquesenior.exception.QuantidadeVendaInvalidaException;
import br.edu.unicap.estoquesenior.model.FormaPagamento;
import br.edu.unicap.estoquesenior.model.Produto;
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
        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocacao -> {
                    Venda venda = invocacao.getArgument(0);
                    venda.setId(100L);
                    return venda;
                });

        VendaRequestDTO dto = new VendaRequestDTO(
                "Maria",
                FormaPagamento.PIX,
                List.of(new ItemVendaRequestDTO(1L, 2))
        );

        Venda venda = vendaService.registrarVenda(dto);

        assertNotNull(venda);
        assertEquals(100L, venda.getId());
        assertEquals("Maria", venda.getClienteNome());
        assertEquals(FormaPagamento.PIX, venda.getFormaPagamento());
        assertEquals(2, venda.getItens().getFirst().getQuantidade());
        assertEquals(
                new BigDecimal("45.00"),
                venda.getItens().getFirst().getValorUnitario()
        );
        assertEquals(8, produto.getQuantidadeEstoque());
        assertNotNull(venda.getDataHora());

        verify(produtoRepository).save(produto);
        verify(vendaRepository).save(any(Venda.class));
    }

    @Test
    void devePermitirVendaSemCliente() {
        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.DINHEIRO,
                List.of(new ItemVendaRequestDTO(1L, 1))
        );

        Venda venda = vendaService.registrarVenda(dto);

        assertNull(venda.getClienteNome());
        assertEquals(
                FormaPagamento.DINHEIRO,
                venda.getFormaPagamento()
        );
    }

    @Test
    void deveConverterClienteEmBrancoParaNulo() {
        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        VendaRequestDTO dto = new VendaRequestDTO(
                "   ",
                FormaPagamento.CARTAO,
                List.of(new ItemVendaRequestDTO(1L, 1))
        );

        Venda venda = vendaService.registrarVenda(dto);

        assertNull(venda.getClienteNome());
        assertEquals(
                FormaPagamento.CARTAO,
                venda.getFormaPagamento()
        );
    }

    @Test
    void deveRemoverEspacosDoNomeDoCliente() {
        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        VendaRequestDTO dto = new VendaRequestDTO(
                "  João da Silva  ",
                FormaPagamento.PIX,
                List.of(new ItemVendaRequestDTO(1L, 1))
        );

        Venda venda = vendaService.registrarVenda(dto);

        assertEquals(
                "João da Silva",
                venda.getClienteNome()
        );
    }

    @Test
    void naoDeveRegistrarVendaComEstoqueInsuficiente() {
        produto.setQuantidadeEstoque(3);

        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.DINHEIRO,
                List.of(new ItemVendaRequestDTO(1L, 5))
        );

        EstoqueInsuficienteException erro = assertThrows(
                EstoqueInsuficienteException.class,
                () -> vendaService.registrarVenda(dto)
        );

        assertEquals(
                "Estoque insuficiente para Fralda Geriátrica.",
                erro.getMessage()
        );

        assertEquals(3, produto.getQuantidadeEstoque());

        verify(
                produtoRepository,
                never()
        ).save(any(Produto.class));

        verify(
                vendaRepository,
                never()
        ).save(any(Venda.class));
    }

    @Test
    void naoDeveRegistrarVendaComQuantidadeZero() {
        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.PIX,
                List.of(new ItemVendaRequestDTO(1L, 0))
        );

        QuantidadeVendaInvalidaException erro = assertThrows(
                QuantidadeVendaInvalidaException.class,
                () -> vendaService.registrarVenda(dto)
        );

        assertEquals(
                "Produto ou quantidade inválida.",
                erro.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                vendaRepository
        );
    }

    @Test
    void naoDeveRegistrarVendaComQuantidadeNegativa() {
        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.PIX,
                List.of(new ItemVendaRequestDTO(1L, -1))
        );

        QuantidadeVendaInvalidaException erro = assertThrows(
                QuantidadeVendaInvalidaException.class,
                () -> vendaService.registrarVenda(dto)
        );

        assertEquals(
                "Produto ou quantidade inválida.",
                erro.getMessage()
        );

        verifyNoInteractions(
                produtoRepository,
                vendaRepository
        );
    }

    @Test
    void naoDeveRegistrarVendaDeProdutoInexistente() {
        when(produtoRepository.buscarPorIdComBloqueio(999L))
                .thenReturn(Optional.empty());

        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.CARTAO,
                List.of(new ItemVendaRequestDTO(999L, 2))
        );

        ProdutoNaoEncontradoException erro = assertThrows(
                ProdutoNaoEncontradoException.class,
                () -> vendaService.registrarVenda(dto)
        );

        assertEquals(
                "Produto não encontrado.",
                erro.getMessage()
        );

        verify(produtoRepository)
                .buscarPorIdComBloqueio(999L);

        verify(
                vendaRepository,
                never()
        ).save(any(Venda.class));
    }

    @Test
    void deveListarTodasAsVendas() {
        Venda venda1 = new Venda();
        Venda venda2 = new Venda();

        when(vendaRepository.findAll())
                .thenReturn(List.of(venda1, venda2));

        List<Venda> resultado =
                vendaService.listar();

        assertEquals(2, resultado.size());

        verify(
                vendaRepository,
                times(1)
        ).findAll();
    }

    @Test
    void deveBuscarVendaPorIdComSucesso() {
        Venda venda = new Venda();
        venda.setId(1L);

        when(vendaRepository.findById(1L))
                .thenReturn(Optional.of(venda));

        Optional<Venda> resultado =
                vendaService.buscarPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(
                1L,
                resultado.get().getId()
        );

        verify(
                vendaRepository,
                times(1)
        ).findById(1L);
    }

    @Test
    void deveRetornarVazioQuandoBuscarVendaPorIdInexistente() {
        when(vendaRepository.findById(99L))
                .thenReturn(Optional.empty());

        Optional<Venda> resultado =
                vendaService.buscarPorId(99L);

        assertTrue(resultado.isEmpty());

        verify(
                vendaRepository,
                times(1)
        ).findById(99L);
    }

    @Test
    void deveRegistrarUmaVendaComVariosProdutos() {
        Produto segundo = new Produto();

        segundo.setId(2L);
        segundo.setNome("Óleo");
        segundo.setPrecoVenda(new BigDecimal("8.90"));
        segundo.setQuantidadeEstoque(10);
        segundo.setEstoqueMinimo(2);

        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        when(produtoRepository.buscarPorIdComBloqueio(2L))
                .thenReturn(Optional.of(segundo));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        VendaRequestDTO dto = new VendaRequestDTO(
                "José",
                FormaPagamento.CARTAO,
                List.of(
                        new ItemVendaRequestDTO(1L, 1),
                        new ItemVendaRequestDTO(2L, 2)
                )
        );

        Venda venda =
                vendaService.registrarVenda(dto);

        assertEquals(2, venda.getItens().size());

        assertEquals(
                new BigDecimal("62.80"),
                venda.getValorTotal()
        );

        assertEquals(
                FormaPagamento.CARTAO,
                venda.getFormaPagamento()
        );

        assertEquals(
                "José",
                venda.getClienteNome()
        );

        assertEquals(
                9,
                produto.getQuantidadeEstoque()
        );

        assertEquals(
                8,
                segundo.getQuantidadeEstoque()
        );

        verify(
                vendaRepository,
                times(1)
        ).save(venda);

        segundo.setPrecoVenda(
                new BigDecimal("99.00")
        );

        assertEquals(
                new BigDecimal("62.80"),
                venda.getValorTotal()
        );
    }

    @Test
    void naoDeveAlterarNenhumEstoqueSeOutroItemForInvalido() {
        Produto segundo = new Produto();

        segundo.setId(2L);
        segundo.setNome("Óleo");
        segundo.setPrecoVenda(
                new BigDecimal("8.90")
        );
        segundo.setQuantidadeEstoque(1);
        segundo.setEstoqueMinimo(1);

        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        when(produtoRepository.buscarPorIdComBloqueio(2L))
                .thenReturn(Optional.of(segundo));

        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.PIX,
                List.of(
                        new ItemVendaRequestDTO(1L, 1),
                        new ItemVendaRequestDTO(2L, 2)
                )
        );

        assertThrows(
                EstoqueInsuficienteException.class,
                () -> vendaService.registrarVenda(dto)
        );

        assertEquals(
                10,
                produto.getQuantidadeEstoque()
        );

        assertEquals(
                1,
                segundo.getQuantidadeEstoque()
        );

        verify(
                produtoRepository,
                never()
        ).save(any());

        verifyNoInteractions(vendaRepository);
    }

    @Test
    void deveSomarQuantidadesDeProdutosRepetidos() {
        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.DINHEIRO,
                List.of(
                        new ItemVendaRequestDTO(1L, 2),
                        new ItemVendaRequestDTO(1L, 3)
                )
        );

        Venda venda =
                vendaService.registrarVenda(dto);

        assertEquals(
                1,
                venda.getItens().size()
        );

        assertEquals(
                5,
                venda.getItens()
                        .getFirst()
                        .getQuantidade()
        );

        assertEquals(
                5,
                produto.getQuantidadeEstoque()
        );
    }

    @Test
    void naoDeveAceitarItensRepetidosAcimaDoEstoque() {
        when(produtoRepository.buscarPorIdComBloqueio(1L))
                .thenReturn(Optional.of(produto));

        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.DINHEIRO,
                List.of(
                        new ItemVendaRequestDTO(1L, 6),
                        new ItemVendaRequestDTO(1L, 5)
                )
        );

        assertThrows(
                EstoqueInsuficienteException.class,
                () -> vendaService.registrarVenda(dto)
        );

        assertEquals(
                10,
                produto.getQuantidadeEstoque()
        );

        verify(
                produtoRepository,
                never()
        ).save(any());

        verifyNoInteractions(vendaRepository);
    }

    @Test
    void naoDeveRegistrarVendaVazia() {
        VendaRequestDTO dto = new VendaRequestDTO(
                null,
                FormaPagamento.PIX,
                List.of()
        );

        assertThrows(
                QuantidadeVendaInvalidaException.class,
                () -> vendaService.registrarVenda(dto)
        );

        verifyNoInteractions(
                produtoRepository,
                vendaRepository
        );
    }
}