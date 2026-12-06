package br.edu.unicap.estoquesenior.service;

import br.edu.unicap.estoquesenior.dto.ItemVendaRequestDTO;
import br.edu.unicap.estoquesenior.dto.VendaRequestDTO;
import br.edu.unicap.estoquesenior.exception.EstoqueInsuficienteException;
import br.edu.unicap.estoquesenior.exception.ProdutoNaoEncontradoException;
import br.edu.unicap.estoquesenior.exception.QuantidadeVendaInvalidaException;
import br.edu.unicap.estoquesenior.model.ItemVenda;
import br.edu.unicap.estoquesenior.model.Produto;
import br.edu.unicap.estoquesenior.model.Venda;
import br.edu.unicap.estoquesenior.repository.ProdutoRepository;
import br.edu.unicap.estoquesenior.repository.VendaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.TreeMap;

@Service
@Transactional
public class VendaService {
    private final ProdutoRepository produtoRepository;
    private final VendaRepository vendaRepository;

    public VendaService(ProdutoRepository produtoRepository, VendaRepository vendaRepository) {
        this.produtoRepository = produtoRepository;
        this.vendaRepository = vendaRepository;
    }

    public Venda registrarVenda(VendaRequestDTO dto) {

        List<ItemVendaRequestDTO> itens = dto.itens();

        if (itens == null || itens.isEmpty()) {
            throw new QuantidadeVendaInvalidaException(
                    "Informe pelo menos um item."
            );
        }

        Map<Long, Integer> quantidades = new TreeMap<>();

        for (ItemVendaRequestDTO item : itens) {
            if (
                    item == null ||
                            item.produtoId() == null ||
                            item.produtoId() <= 0 ||
                            item.quantidade() == null ||
                            item.quantidade() <= 0
            ) {
                throw new QuantidadeVendaInvalidaException(
                        "Produto ou quantidade inválida."
                );
            }

            try {
                quantidades.merge(
                        item.produtoId(),
                        item.quantidade(),
                        Math::addExact
                );
            } catch (ArithmeticException ex) {
                throw new QuantidadeVendaInvalidaException(
                        "Quantidade excede o limite permitido."
                );
            }
        }

        Venda venda = new Venda();
        venda.setDataHora(LocalDateTime.now());

        String clienteNome = dto.clienteNome();

        if (clienteNome != null) {
            clienteNome = clienteNome.trim();

            if (clienteNome.isBlank()) {
                clienteNome = null;
            }
        }

        venda.setClienteNome(clienteNome);
        venda.setFormaPagamento(dto.formaPagamento());

        for (var entrada : quantidades.entrySet()) {
            Produto produto = produtoRepository.buscarPorIdComBloqueio(entrada.getKey())
                    .orElseThrow(() -> new ProdutoNaoEncontradoException("Produto não encontrado."));
            if (entrada.getValue() > produto.getQuantidadeEstoque()) {
                throw new EstoqueInsuficienteException("Estoque insuficiente para " + produto.getNome() + ".");
            }
            ItemVenda item = new ItemVenda();
            item.setProduto(produto);
            item.setQuantidade(entrada.getValue());
            item.setValorUnitario(produto.getPrecoVenda());
            venda.getItens().add(item);
        }
        for (ItemVenda item : venda.getItens()) {
            Produto produto = item.getProduto();
            produto.setQuantidadeEstoque(produto.getQuantidadeEstoque() - item.getQuantidade());
            produtoRepository.save(produto);
        }
        return vendaRepository.save(venda);
    }

    @Transactional(readOnly = true)
    public List<Venda> listar() {
        return vendaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Venda> buscarPorId(Long id) {
        return vendaRepository.findById(id);
    }
}
